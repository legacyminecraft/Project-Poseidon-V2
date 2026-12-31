package com.legacyminecraft.poseidon.migration;

import com.legacyminecraft.poseidon.config.PoseidonConfigurations;
import com.legacyminecraft.poseidon.config.PoseidonGlobalConfig;
import com.legacyminecraft.poseidon.config.PoseidonWorldConfig;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.configurate.ConfigurationNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BukkitConfigMigration {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss-SSS");
    private static final Logger log = LoggerFactory.getLogger(BukkitConfigMigration.class);

    public static void run(Path bukkitConfigPath) {
        try {
            runThrowing(bukkitConfigPath);
        } catch (Exception e) {
            log.error("Failed to migrate Bukkit configuration file");
            throw new RuntimeException(e);
        }
    }

    private static void runThrowing(Path bukkitConfigPath) throws Exception {
        if (Files.notExists(bukkitConfigPath)) {
            return;
        }

        log.info("Migrating Bukkit configuration file");

        YamlConfigurationLoader loader = PoseidonConfigurations.createLoaderBuilder()
                .path(bukkitConfigPath)
                .build();

        ConfigurationNode bukkitConfig = loader.load();
        PoseidonGlobalConfig globalConfig = PoseidonGlobalConfig.getInstance();
        PoseidonWorldConfig worldDefaults = PoseidonWorldConfig.getDefaults();

        ConfigurationNode settings = bukkitConfig.node("settings");
        globalConfig.plugins.updateFolder = settings.node("update-folder").getString(globalConfig.plugins.updateFolder);
        globalConfig.misc.permissionsFile = settings.node("permissions-file").getString(globalConfig.misc.permissionsFile);
        worldDefaults.spawnProtectionRadius = Math.max(0, settings.node("spawn-radius").getInt(worldDefaults.spawnProtectionRadius));

        ConfigurationNode aliasesNode = bukkitConfig.node("aliases");
        if (!aliasesNode.virtual()) {
            Map<String, List<String>> aliases = new LinkedHashMap<>();
            for (Map.Entry<Object, ? extends ConfigurationNode> entry : aliasesNode.childrenMap().entrySet()) {
                List<String> commands = entry.getValue().getList(String.class);
                if (commands != null) {
                    aliases.put(entry.getKey().toString(), commands);
                }
            }
            globalConfig.commands.aliases = aliases;
        }

        Map<String, String> worldGenerators = new LinkedHashMap<>(globalConfig.plugins.worldGenerators);
        for (Map.Entry<Object, ? extends ConfigurationNode> entry : bukkitConfig.node("worlds").childrenMap().entrySet()) {
            String generator = entry.getValue().node("generator").getString("");
            if (!generator.isEmpty()) {
                worldGenerators.put(entry.getKey().toString(), generator);
            }
        }
        globalConfig.plugins.worldGenerators = worldGenerators;

        PoseidonGlobalConfig.save();
        PoseidonWorldConfig.saveDefaults();
        Files.move(bukkitConfigPath, bukkitConfigPath.resolveSibling(
                bukkitConfigPath.getFileName() + "." + FORMATTER.format(ZonedDateTime.now()) + ".migrated"));

        log.info("Successfully migrated Bukkit configuration file");
    }
}
