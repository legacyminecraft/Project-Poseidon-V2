package org.bukkit.command;

import com.legacyminecraft.poseidon.command.brigadier.BrigadierCommandExecutor;
import com.legacyminecraft.poseidon.command.brigadier.CommandSourceStack;
import com.legacyminecraft.poseidon.command.brigadier.CommandSyntaxExceptionHandler;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.bukkit.Server;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.bukkit.util.Java15Compat.Arrays_copyOfRange;

public class SimpleCommandMap implements CommandMap {
    protected final Map<String, Command> knownCommands = new HashMap<>();
    protected final Set<String> aliases = new HashSet<>();
    private final Server server;
    protected final Map<String, Command> fallbackCommands = new HashMap<>(); // Poseidon - not static, Set<VanillaCommand> -> Map<String, Command>

    public SimpleCommandMap(final Server server) {
        this.server = server;
        // Poseidon start - move command registration to CraftServer constructor
        //setDefaultCommands(server);
    }

    protected void setDefaultCommands(final Server server) { // Poseidon - private -> protected
        /*register("bukkit", new VersionCommand("version"));
        register("bukkit", new ReloadCommand("reload"));
        register("bukkit", new PluginsCommand("plugins"));*/
    }
    // Poseidon end

    /**
     * {@inheritDoc}
     */
    public void registerAll(String fallbackPrefix, List<Command> commands) {
        if (commands != null) {
            for (Command c : commands) {
                register(fallbackPrefix, c);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    public boolean register(String fallbackPrefix, Command command) {
        return register(command.getName(), fallbackPrefix, command);
    }

    // Poseidon start - brigadier command API
    /**
     * {@inheritDoc}
     */
    public boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, String description) {
        return register(plugin, node, description, List.of());
    }

    /**
     * {@inheritDoc}
     */
    public boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, String description, Collection<String> aliases) {
        return register(plugin, node, CommandSyntaxExceptionHandler.sendMessage(), description, aliases);
    }

    /**
     * {@inheritDoc}
     */
    public boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, CommandSyntaxExceptionHandler exceptionHandler, String description) {
        return register(plugin, node, exceptionHandler, description, List.of());
    }

    /**
     * {@inheritDoc}
     */
    public boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, CommandSyntaxExceptionHandler exceptionHandler, String description, Collection<String> aliases) {
        if (plugin == null) {
            throw new IllegalArgumentException("Plugin cannot be null");
        } else if (!plugin.isEnabled()) {
            throw new IllegalPluginAccessException("Plugin attempted to register command " + node.getName() + " while not enabled");
        }

        PluginCommand command = new PluginCommand(node.getName(), plugin);
        command.setExecutor(new BrigadierCommandExecutor(node, exceptionHandler));
        command.setDescription(description);
        command.setAliases(new ArrayList<>(aliases));
        return register(plugin.getDescription().getName(), command);
    }
    // Poseidon end

    /**
     * {@inheritDoc}
     */
    public boolean register(String label, String fallbackPrefix, Command command) {
        boolean registeredPassedLabel = register(label, fallbackPrefix, command, false);

        Iterator<String> iterator = command.getAliases().iterator();
        while (iterator.hasNext()) {
            if (!register(iterator.next(), fallbackPrefix, command, true)) {
                iterator.remove();
            }
        }

        // Register to us so further updates of the commands label and aliases are postponed until its reregistered
        command.register(this);

        return registeredPassedLabel;
    }

    /**
     * Registers a command with the given name is possible, otherwise uses fallbackPrefix to create a unique name if its not an alias
     * @param label the name of the command, without the '/'-prefix.
     * @param fallbackPrefix a prefix which is prepended to the command with a ':' one or more times to make the command unique
     * @param command the command to register
     * @return true if command was registered with the passed in label, false otherwise.
     * If isAlias was true a return of false indicates no command was registerd
     * If isAlias was false a return of false indicates the fallbackPrefix was used one or more times to create a unique name for the command
     */
    private synchronized boolean register(String label, String fallbackPrefix, Command command, boolean isAlias) {
        String lowerLabel = label.trim().toLowerCase();

        if (isAlias && this.knownCommands.containsKey(lowerLabel)) {
            // Request is for an alias and it conflicts with a existing command or previous alias ignore it
            // Note: This will mean it gets removed from the commands list of active aliases
            return false;
        }

        String lowerPrefix = fallbackPrefix.trim().toLowerCase();
        boolean registerdPassedLabel = true;

        // If the command exists but is an alias we overwrite it, otherwise we rename it based on the fallbackPrefix
        while (this.knownCommands.containsKey(lowerLabel) && !this.aliases.contains(lowerLabel)) {
            lowerLabel = lowerPrefix + ":" + lowerLabel;
            registerdPassedLabel = false;
        }

        if (isAlias) {
            this.aliases.add(lowerLabel);
        } else {
            // Ensure lowerLabel isn't listed as a alias anymore and update the commands registered name
            this.aliases.remove(lowerLabel);
            command.setLabel(lowerLabel);
        }
        this.knownCommands.put(lowerLabel, command);

        return registerdPassedLabel;
    }

    protected @Nullable Command getFallback(String label) {
        return this.fallbackCommands.get(label); // Poseidon
    }

    /**
     * {@inheritDoc}
     */
    public boolean dispatch(CommandSender sender, String commandLine) throws CommandException {
        String[] args = commandLine.split(" ");

        if (args.length == 0) {
            return false;
        }

        String sentCommandLabel = args[0].toLowerCase();
        Command target = getCommand(sentCommandLabel);
        if (target == null) {
            target = getFallback(sentCommandLabel); // Poseidon - pass sentCommandLabel
        }
        if (target == null) {
            return false;
        }

        try {
            // Note: we don't return the result of target.execute as thats success / failure, we return handled (true) or not handled (false)
            target.execute(sender, sentCommandLabel, Arrays_copyOfRange(args, 1, args.length));
        } catch (CommandException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new CommandException("Unhandled exception executing '" + commandLine + "' in " + target, ex);
        }

        // return true as command was handled
        return true;
    }

    public synchronized void clearCommands() {
        for (Map.Entry<String, Command> entry : this.knownCommands.entrySet()) {
            entry.getValue().unregister(this);
        }
        this.knownCommands.clear();
        this.aliases.clear();
        setDefaultCommands(this.server);
    }

    public @Nullable Command getCommand(String name) {
        return this.knownCommands.get(name.toLowerCase());
    }

    // Poseidon start - backport getKnownCommands
    public Map<String, Command> getKnownCommands() {
        return this.knownCommands;
    }
    // Poseidon end

    public void registerServerAliases() {
        Map<String, String[]> values = this.server.getCommandAliases();

        for (String alias : values.keySet()) {
            String[] targetNames = values.get(alias);
            List<Command> targets = new ArrayList<>();
            String bad = "";

            for (String name : targetNames) {
                Command command = getCommand(name);

                if (command == null) {
                    bad += name + ", ";
                } else {
                    targets.add(command);
                }
            }

            // We register these as commands so they have absolute priority.

            if (!targets.isEmpty()) {
                this.knownCommands.put(alias.toLowerCase(), new MultipleCommandAlias(alias.toLowerCase(), targets.toArray(new Command[0])));
            } else {
                this.knownCommands.remove(alias.toLowerCase());
            }

            if (!bad.isEmpty()) {
                bad = bad.substring(0, bad.length() - 2);
                this.server.getLogger().warning("The following command(s) could not be aliased under '" + alias + "' because they do not exist: " + bad);
            }
        }
    }
}
