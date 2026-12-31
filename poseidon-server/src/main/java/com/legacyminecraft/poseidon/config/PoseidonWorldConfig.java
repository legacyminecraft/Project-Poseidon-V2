package com.legacyminecraft.poseidon.config;

import com.legacyminecraft.poseidon.config.constraint.Positive;
import com.legacyminecraft.poseidon.config.constraint.PositiveOrZero;
import com.legacyminecraft.poseidon.config.transformation.world.WorldConfigTransformations;
import org.bukkit.Material;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.loader.HeaderMode;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.PostProcess;
import org.spongepowered.configurate.serialize.SerializationException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static com.legacyminecraft.poseidon.config.PoseidonConfigurations.CONFIG_FOLDER;
import static com.legacyminecraft.poseidon.config.PoseidonConfigurations.WORLD_CONFIG_FILE_NAME;
import static com.legacyminecraft.poseidon.config.PoseidonConfigurations.WORLD_DEFAULTS_FILE_NAME;

@ConfigSerializable
public final class PoseidonWorldConfig {

    private static final String DEFAULTS_HEADER = """
        This is the world defaults configuration file for Poseidon.
        As you can see, there's a lot to configure. Some options may impact gameplay, so use
        with caution, and make sure you know what each option does before configuring.

        If you need help with the configuration or have any questions related to Poseidon,
        join us in our Discord or check the wiki page.

        Wiki: https://github.com/legacyminecraft/Project-Poseidon-V2/wiki
        Discord: https://discord.gg/FwKg676""";

    private static final String WORLD_HEADER = """
        This is a world configuration file for Poseidon.
        This file may start empty but can be filled with settings to override ones in %s/%s

        World: %s""";

    private static final Path DEFAULTS_PATH;
    private static final YamlConfigurationLoader DEFAULTS_LOADER;

    private static volatile @Nullable PoseidonWorldConfig defaults;

    static {
        DEFAULTS_PATH = Paths.get(CONFIG_FOLDER).resolve(WORLD_DEFAULTS_FILE_NAME);
        DEFAULTS_LOADER = PoseidonConfigurations.createLoaderBuilder()
                .path(DEFAULTS_PATH)
                .defaultOptions(opt -> opt.header(DEFAULTS_HEADER))
                .build();
    }

    public static PoseidonWorldConfig getDefaults() {
        if (defaults == null) {
            loadDefaults();
        }
        return defaults;
    }

    public static synchronized void loadDefaults() {
        boolean isFirstLoad = Files.notExists(DEFAULTS_PATH);

        try {
            ConfigurationNode node = DEFAULTS_LOADER.load();
            if (!isFirstLoad) {
                WorldConfigTransformations.applyToDefaults(node);
            }
            defaults = node.require(PoseidonWorldConfig.class);
            saveDefaults();
        } catch (ConfigurateException e) {
            throw new RuntimeException(e);
        }
    }

    public static synchronized void saveDefaults() {
        try {
            DEFAULTS_LOADER.save(DEFAULTS_LOADER.createNode().set(defaults));
        } catch (ConfigurateException e) {
            throw new RuntimeException(e);
        }
    }

    public static synchronized PoseidonWorldConfig load(Path worldFolder) {
        Path path = worldFolder.resolve(WORLD_CONFIG_FILE_NAME);
        boolean isFirstLoad = Files.notExists(path);

        YamlConfigurationLoader loader = PoseidonConfigurations.createLoaderBuilder()
                .path(path)
                .headerMode(HeaderMode.PRESERVE)
                .defaultOptions(opt -> opt.header(
                        WORLD_HEADER.formatted(CONFIG_FOLDER, WORLD_DEFAULTS_FILE_NAME, worldFolder.getFileName())))
                .build();

        try {
            ConfigurationNode defaultsNode = loader.createNode().set(getDefaults());
            ConfigurationNode node = loader.load();
            if (!isFirstLoad) {
                WorldConfigTransformations.applyToWorld(node);
            }
            loader.save(node);
            node.mergeFrom(defaultsNode);
            return node.require(PoseidonWorldConfig.class);
        } catch (ConfigurateException e) {
            throw new RuntimeException(e);
        }
    }

    @Comment("The version of this configuration file. Used for automatic migrations, do not change this.")
    public int version = WorldConfigTransformations.LATEST_VERSION;

    @Comment("Settings to prevent cheating.")
    public Anticheat anticheat;

    @ConfigSerializable
    public static final class Anticheat {
        @Comment("""
            Hides ores from players using x-ray by sending them fake blocks in place of blocks that are not exposed.
            Players with the permission 'poseidon.anticheat.anti-xray.exempt' (operators by default) are not affected.
            All of these settings require a restart to take effect.""")
        public AntiXray antiXray;

        @ConfigSerializable
        public static final class AntiXray {
            @Comment("Whether to enable anti-xray.")
            public boolean enabled = false;

            @Comment("The minimum number of consecutive hidden blocks that are replaced with the same fake block.")
            @Positive
            public int minSegmentSize = 3;

            @Comment("""
                The maximum number of consecutive hidden blocks that are replaced with the same fake block.
                Must not be smaller than 'min-segment-size'.""")
            @Positive
            public int maxSegmentSize = 64;

            @Comment("The blocks that are replaced with fake blocks when they are not exposed.")
            public List<Material> obfuscatedBlocks = List.of(
                    Material.STONE,
                    Material.DIRT,
                    Material.GRAVEL,
                    Material.GOLD_ORE,
                    Material.IRON_ORE,
                    Material.COAL_ORE,
                    Material.LAPIS_ORE,
                    Material.DIAMOND_ORE,
                    Material.REDSTONE_ORE,
                    Material.GLOWING_REDSTONE_ORE
            );

            @Comment("The blocks to choose fake blocks from. If empty, stone is used.")
            public List<Material> replacementBlocks = List.of(
                    Material.GOLD_ORE,
                    Material.IRON_ORE,
                    Material.COAL_ORE,
                    Material.LAPIS_ORE,
                    Material.DIAMOND_ORE,
                    Material.REDSTONE_ORE,
                    Material.MOSSY_COBBLESTONE
            );

            @PostProcess
            private void postProcess() throws SerializationException {
                if (this.maxSegmentSize < this.minSegmentSize) {
                    throw new SerializationException("max-segment-size must not be smaller than min-segment-size");
                }

                for (Material material : this.obfuscatedBlocks) {
                    if (material.getId() <= 0 || material.getId() > 96) {
                        throw new SerializationException(material + " is not a valid material for obfuscated-blocks");
                    }
                }

                for (Material material : this.replacementBlocks) {
                    if (material.getId() <= 0 || material.getId() > 96) {
                        throw new SerializationException(material + " is not a valid material for replacement-blocks");
                    }
                }
            }
        }

        @Comment("""
            Detects players who move too far at once. Players with the permission
            'poseidon.anticheat.quick-movement-flagging.exempt' (operators by default) are not affected.""")
        public QuickMovementFlagging quickMovementFlagging;

        @ConfigSerializable
        public static final class QuickMovementFlagging {
            @Comment("Whether to enable quick movement flagging.")
            public boolean enabled = true;

            @Comment("""
                The square of the distance in blocks a player can move at once before being flagged,
                e.g. 100.0 for a distance of 10 blocks.""")
            @Positive
            public double threshold = 200.0;

            @Comment("""
                What to do with a flagged player.
                KICK: Kicks the player.
                TELEPORT_BACK: Teleports the player back to their previous position.""")
            public MovementFlagAction action = MovementFlagAction.KICK;
        }

        @Comment("""
            Detects players whose position differs from the one calculated by the server,
            e.g. because they moved through blocks. Players with the permission
            'poseidon.anticheat.wrong-movement-flagging.exempt' (operators by default) are not affected.""")
        public WrongMovementFlagging wrongMovementFlagging;

        @ConfigSerializable
        public static final class WrongMovementFlagging {
            @Comment("Whether to enable wrong movement flagging.")
            public boolean enabled = true;

            @Comment("""
                The square of the distance in blocks a player's position can differ before being flagged,
                e.g. 0.0625 for a distance of 0.25 blocks.""")
            @Positive
            public double threshold = 0.0625;

            @Comment("""
                What to do with a flagged player.
                KICK: Kicks the player.
                TELEPORT_BACK: Teleports the player back to their previous position.""")
            public MovementFlagAction action = MovementFlagAction.TELEPORT_BACK;
        }

        public enum MovementFlagAction {
            KICK,
            TELEPORT_BACK
        }
    }

    @Comment("Settings for the behavior of blocks.")
    public Blocks blocks;

    @ConfigSerializable
    public static final class Blocks {
        @Comment("Whether to fix piston bugs that allow blocks to be duplicated or turned into other blocks.")
        public boolean fixPistonPhysics = true;

        @Comment("Whether to fix the duplication of falling blocks (sand and gravel) using pistons.")
        public boolean fixFallingBlockDuplication = true;

        @Comment("""
            Whether removing a sponge updates all blocks within a radius of 2 blocks, as in vanilla.
            Disabling this improves performance.""")
        public boolean spongesTriggerBlockUpdates = false;

        @Comment("Whether locked chests disappear over time, as in vanilla.")
        public boolean lockedChestsDecay = true;

        @Comment("""
            Whether stairs can be placed while a player or another entity is in the open corner of the stair block.
            In vanilla, entities anywhere in the block prevent stairs from being placed.""")
        public boolean fixStairPlacement = true;
    }

    @Comment("Settings for chunks.")
    public Chunks chunks;

    @ConfigSerializable
    public static final class Chunks {
        @Comment("""
            The radius in chunks around each player in which chunks are ticked, e.g. for crops to grow.
            Limited by the view distance of the server.""")
        @PositiveOrZero
        public int chunkTickingRange = 9;

        @Comment("""
            Whether to regenerate chunks that could not be loaded because they are corrupt.
            Everything that was in such a chunk is lost.""")
        public boolean regenerateCorruptChunks = false;
    }

    @Comment("Settings for entities.")
    public Entities entities;

    @ConfigSerializable
    public static final class Entities {
        @Comment("""
            The number of mobs of each type above which no more of them spawn naturally.
            The caps apply per 256 chunks in which mobs can spawn,
            or to the area around each player if 'per-player-mob-spawning' is enabled.""")
        public MobCaps mobCaps;

        @ConfigSerializable
        public static final class MobCaps {
            @Comment("The mob cap for monsters.")
            @PositiveOrZero
            public int monsters = 70;

            @Comment("The mob cap for land animals.")
            @PositiveOrZero
            public int animals = 15;

            @Comment("The mob cap for water mobs, i.e. squids.")
            @PositiveOrZero
            public int waterMobs = 5;
        }

        @Comment("Stops mob spawners from spawning mobs if there are too many mobs of the same type nearby.")
        public MobSpawnerEntityLimit mobSpawnerEntityLimit;

        @ConfigSerializable
        public static final class MobSpawnerEntityLimit {
            @Comment("Whether to enable the mob spawner entity limit.")
            public boolean enabled = true;

            @Comment("The number of nearby mobs of the same type at which a mob spawner stops spawning.")
            @PositiveOrZero
            public int limit = 150;

            @Comment("""
                The horizontal radius in blocks around the mob spawner in which mobs are counted.
                Mobs at any height are included.""")
            @Positive
            public int radius = 128;
        }

        @Comment("""
            The radius in chunks around each player in which mobs can spawn naturally.
            Limited by the view distance of the server.""")
        @PositiveOrZero
        public int mobSpawningRange = 8;

        @Comment("""
            Whether to apply the mob caps to each player individually instead of the whole world.
            This distributes mobs more evenly between players.""")
        public boolean perPlayerMobSpawning = false;

        @Comment("Whether to fix the death animation of players not being displayed to other players.")
        public boolean fixPlayerDeathAnimation = true;
    }

    @Comment("Settings for world generation. Only affects newly generated chunks.")
    public Generation generation;

    @ConfigSerializable
    public static final class Generation {
        @Comment("""
            Whether to generate ores randomly instead of based on the world seed.
            This prevents players from using the seed to locate ores.""")
        public boolean randomizeOreGeneration = false;
    }

    @Comment("Settings for items on the ground.")
    public Items items;

    @ConfigSerializable
    public static final class Items {
        @Comment("Merges nearby items on the ground into a single stack, which reduces the number of entities.")
        public Merging merging;

        @ConfigSerializable
        public static final class Merging {
            @Comment("Whether to enable item merging.")
            public boolean enabled = false;

            @Comment("The horizontal radius in blocks in which items are merged.")
            @Positive
            public double horizontalRadius = 0.5;

            @Comment("The vertical radius in blocks in which items are merged.")
            @Positive
            public double verticalRadius = 0.25;
        }

        @Comment("Whether to expand the range in which players pick up items by half a block above and below them.")
        public boolean expandVerticalPickupRange = true;
    }

    @Comment("""
        The radius in blocks around the world spawn in which players spawn randomly.
        Set to 0 to always spawn players at the same position.""")
    @PositiveOrZero
    public int spawnRandomizationRadius = 10;

    @Comment("""
        The radius in blocks around the world spawn in which only operators can build.
        Set to 0 to disable spawn protection.""")
    @PositiveOrZero
    public int spawnProtectionRadius = 16;

    @Comment("Whether to move players who are stuck inside blocks upwards to a free position when they join.")
    public boolean teleportToHighestSafeBlockOnJoin = false;
}
