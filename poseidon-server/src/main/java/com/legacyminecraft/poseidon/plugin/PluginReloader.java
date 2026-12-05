package com.legacyminecraft.poseidon.plugin;

import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.plugin.InvalidDescriptionException;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.bukkit.scheduler.BukkitWorker;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PluginReloader {
    private static final Logger log = LoggerFactory.getLogger(PluginReloader.class);
    private static final int WORKER_POLL_COUNT = 50;
    private static final long WORKER_POLL_MILLIS = 50;

    public record Result(boolean success, List<String> messages) {
    }

    private record Candidate(File file, PluginDescriptionFile description, boolean fromUpdateFolder) {
    }

    private record Entry(String name, File file, boolean wasEnabled) {
    }

    private static final class ReloadException extends Exception {
        ReloadException(String message) {
            super(message);
        }

        ReloadException(String message, Throwable cause) {
            super(message, cause);
        }
    }


    public static final String UPDATE_DIRECTORY_NAME = "plugin-update";

    public static File updateDirectory(File pluginsFolder) {
        File parent = pluginsFolder.getAbsoluteFile().getParentFile();
        return new File(parent, UPDATE_DIRECTORY_NAME);
    }

    public static void ensureUpdateDirectory(File pluginsFolder) {
        File directory = updateDirectory(pluginsFolder);
        if (!directory.isDirectory() && !directory.mkdirs()) {
            log.warn("Could not create the plugin update folder {}", directory);
        }
    }

    private final CraftServer server;
    private final PluginManager pluginManager;

    public PluginReloader(CraftServer server) {
        this.server = server;
        this.pluginManager = server.getPluginManager();
    }

    public Result reload(String requestedName) {
        List<String> messages = new ArrayList<>();

        Plugin target = findPlugin(requestedName);
        if (target == null) {
            return failure("No plugin named '" + requestedName + "' is loaded.");
        }

        String name = target.getDescription().getName();
        String oldVersion = target.getDescription().getVersion();

        List<PluginDescriptionFile> loadOrder = new ArrayList<>();
        for (Plugin plugin : pluginManager.getPlugins()) {
            if (!(plugin.getPluginLoader() instanceof JavaPluginLoader)) {
                continue;
            }
            loadOrder.add(plugin.getDescription());
        }

        if (!(target.getPluginLoader() instanceof JavaPluginLoader loader)) {
            return failure(name + " was not loaded by the Java plugin loader and cannot be reloaded.");
        }

        List<Entry> affected = new ArrayList<>();
        Set<String> affectedNames = new HashSet<>(PluginDependencies.computeAffected(loadOrder, name));
        for (Plugin plugin : pluginManager.getPlugins()) {
            String pluginName = plugin.getDescription().getName();
            if (affectedNames.contains(pluginName)) {
                if (!(plugin.getPluginLoader() instanceof JavaPluginLoader pluginLoader)) {
                    return failure(pluginName + " (which depends on " + name + ") was not loaded by the Java plugin loader and cannot be reloaded.");
                }
                affected.add(new Entry(pluginName, pluginLoader.getPluginFile(plugin), plugin.isEnabled()));
            }
        }

        File oldFile = loader.getPluginFile(target);
        File pluginsDirectory = oldFile.getAbsoluteFile().getParentFile();

        Candidate candidate;
        try {
            candidate = findCandidate(loader, name, oldFile, pluginsDirectory);
            checkDependencies(candidate.description(), affectedNames);
        } catch (ReloadException e) {
            return failure(e.getMessage());
        }

        String newVersion = candidate.description().getVersion();
        log.info("Reloading {} {} -> {} ({})", name, oldVersion, newVersion,
                candidate.fromUpdateFolder() ? "from the update folder" : "from its own file");

        // Unload dependents first, the target last
        for (int i = affected.size() - 1; i >= 0; i--) {
            Plugin plugin = pluginManager.getPlugin(affected.get(i).name());
            if (plugin != null) {
                pluginManager.unloadPlugin(plugin);
            }
        }
        waitForWorkers(affectedNames);

        // Swap the jar and bring the new version up
        Entry targetEntry = affected.stream().filter(e -> e.name().equals(name)).findFirst().orElseThrow();
        Path updateDirectory = candidate.fromUpdateFolder() ? candidate.file().toPath().toAbsolutePath().getParent() : null;
        Path backup = null;
        Path installed = oldFile.toPath();
        boolean oldMovedToBackup = false;
        boolean newMovedIn = false;

        Plugin reloaded = null;
        String failureMessage = null;

        try {
            if (updateDirectory != null) {
                backup = backupPath(updateDirectory, name, oldVersion);
                Files.createDirectories(backup.getParent());
                Files.move(oldFile.toPath(), backup);
                oldMovedToBackup = true;

                installed = pluginsDirectory.toPath().resolve(candidate.file().getName());
                Files.move(candidate.file().toPath(), installed);
                newMovedIn = true;
            }

            reloaded = loadPlugin(installed.toFile(), targetEntry.wasEnabled());
        } catch (IOException | ReloadException e) {
            failureMessage = describe(e);
            log.error("Failed to reload {} {}", name, newVersion, e);
        }

        if (failureMessage != null) {
            messages.add("Could not load " + name + " " + newVersion + ": " + failureMessage);

            if (updateDirectory != null) {
                try {
                    if (newMovedIn) {
                        Files.move(installed, updateDirectory.resolve(candidate.file().getName() + ".failed"), StandardCopyOption.REPLACE_EXISTING);
                    }
                    if (oldMovedToBackup) {
                        Files.move(backup, oldFile.toPath());
                    }
                    reloaded = loadPlugin(oldFile, targetEntry.wasEnabled());
                    messages.add("Rolled back to " + name + " " + oldVersion + ". The rejected jar was renamed to "
                            + candidate.file().getName() + ".failed in the update folder.");
                } catch (IOException | ReloadException e) {
                    log.error("Failed to roll back {}", name, e);
                    messages.add("Rollback to " + name + " " + oldVersion + " failed: " + describe(e) + ". The plugin is not loaded.");
                }
            } else {
                messages.add(name + " is not loaded: its jar was replaced in place so there is no previous version to roll back to.");
            }
        }

        // Bring back the plugins that depend on the target
        List<String> reloadedDependents = new ArrayList<>();
        for (Entry entry : affected) {
            if (entry.name().equals(name)) {
                continue;
            }

            try {
                loadPlugin(entry.file(), entry.wasEnabled());
                reloadedDependents.add(entry.name());
            } catch (ReloadException e) {
                log.error("Failed to reload dependent plugin {}", entry.name(), e);
                messages.add("Could not reload " + entry.name() + ": " + describe(e));
            }
        }

        server.registerServerAliases();

        boolean success = reloaded != null && failureMessage == null;
        if (success) {
            messages.add(0, "Reloaded " + name + " " + oldVersion + " -> " + reloaded.getDescription().getVersion() + ".");
        }
        if (!reloadedDependents.isEmpty()) {
            messages.add("Also reloaded dependent plugins: " + String.join(", ", reloadedDependents) + ".");
        }

        return new Result(success, List.copyOf(messages));
    }

    private @Nullable Plugin findPlugin(String name) {
        Plugin exact = pluginManager.getPlugin(name);
        if (exact != null) {
            return exact;
        }

        for (Plugin plugin : pluginManager.getPlugins()) {
            if (plugin.getDescription().getName().equalsIgnoreCase(name)) {
                return plugin;
            }
        }
        return null;
    }

    private Candidate findCandidate(JavaPluginLoader loader, String name, File ownFile, File pluginsDirectory) throws ReloadException {
        // The dedicated folder in the server root take prio
        List<File> updateDirectories = new ArrayList<>();
        updateDirectories.add(updateDirectory(pluginsDirectory));
        String updateFolder = server.getUpdateFolder();
        if (!updateFolder.isEmpty()) {
            updateDirectories.add(new File(pluginsDirectory, updateFolder));
        }

        for (File updateDirectory : updateDirectories) {
            File[] files = updateDirectory.listFiles((dir, fileName) -> fileName.toLowerCase().endsWith(".jar"));
            Candidate newest = null;

            if (files != null) {
                for (File file : files) {
                    try {
                        PluginDescriptionFile description = loader.getPluginDescription(file);
                        if (description.getName().equals(name) && (newest == null || file.lastModified() > newest.file().lastModified())) {
                            newest = new Candidate(file, description, true);
                        }
                    } catch (InvalidDescriptionException e) {
                        log.warn("Ignoring '{}' in {}: {}", file.getName(), updateDirectory, e.getMessage());
                    }
                }
            }

            if (newest != null) {
                return newest;
            }
        }

        if (!ownFile.isFile()) {
            throw new ReloadException("The jar of " + name + " (" + ownFile.getName() + ") no longer exists and there is no replacement in the update folder.");
        }

        try {
            PluginDescriptionFile description = loader.getPluginDescription(ownFile);
            if (!description.getName().equals(name)) {
                throw new ReloadException(ownFile.getName() + " now contains the plugin '" + description.getName() + "' instead of '" + name + "'.");
            }
            return new Candidate(ownFile, description, false);
        } catch (InvalidDescriptionException e) {
            throw new ReloadException(ownFile.getName() + " is not a valid plugin: " + describe(e), e);
        }
    }

    private void checkDependencies(PluginDescriptionFile description, Set<String> reloadingNames) throws ReloadException {
        List<String> depend = description.getDepend();
        if (depend == null) {
            return;
        }

        for (String dependency : depend) {
            if (!reloadingNames.contains(dependency) && pluginManager.getPlugin(dependency) == null) {
                throw new ReloadException("The new version of " + description.getName() + " requires the plugin '" + dependency + "', which is not loaded.");
            }
        }
    }

    private static Path backupPath(Path updateDirectory, String name, String version) {
        String base = (name + "-" + version).replaceAll("[^A-Za-z0-9._-]", "_");
        Path backupDirectory = updateDirectory.resolve("backup");
        Path path = backupDirectory.resolve(base + ".jar");

        if (Files.exists(path)) {
            path = backupDirectory.resolve(base + "-" + System.currentTimeMillis() + ".jar");
        }
        return path;
    }

    private Plugin loadPlugin(File file, boolean enable) throws ReloadException {
        Plugin plugin;
        try {
            plugin = pluginManager.loadPlugin(file);
        } catch (Exception e) {
            throw new ReloadException(describe(e), e);
        }

        if (plugin == null) {
            throw new ReloadException(file.getName() + " is not a valid plugin file.");
        }

        try {
            try {
                plugin.onLoad();
            } catch (Throwable e) {
                throw new ReloadException("onLoad() failed: " + describe(e), e);
            }

            if (enable) {
                server.loadPlugin(plugin);

                Throwable enableFailure = plugin.getPluginLoader() instanceof JavaPluginLoader loader ? loader.getEnableFailure(plugin) : null;
                if (enableFailure != null) {
                    throw new ReloadException("onEnable() failed: " + describe(enableFailure), enableFailure);
                }
            }
        } catch (ReloadException e) {
            pluginManager.unloadPlugin(plugin);
            throw e;
        }

        return plugin;
    }

    private void waitForWorkers(Set<String> pluginNames) {
        for (int i = 0; i < WORKER_POLL_COUNT && hasWorkers(pluginNames); i++) {
            try {
                Thread.sleep(WORKER_POLL_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        for (BukkitWorker worker : server.getScheduler().getActiveWorkers()) {
            Plugin owner = worker.getOwner();
            if (pluginNames.contains(owner.getDescription().getName())) {
                log.error("Nag author(s) {} of '{}': this plugin is not properly shutting down its async tasks when it is being reloaded. "
                        + "This may cause conflicts with the newly loaded version of the plugin.", owner.getDescription().getAuthors(), owner.getDescription().getName());
            }
        }
    }

    private boolean hasWorkers(Set<String> pluginNames) {
        for (BukkitWorker worker : server.getScheduler().getActiveWorkers()) {
            if (pluginNames.contains(worker.getOwner().getDescription().getName())) {
                return true;
            }
        }
        return false;
    }

    private static String describe(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null && cause.getMessage() == null) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null ? cause.getClass().getSimpleName() : message;
    }

    private static Result failure(String message) {
        return new Result(false, List.of(message));
    }
}
