package com.legacyminecraft.poseidon.config;

import com.legacyminecraft.poseidon.config.constraint.Max;
import com.legacyminecraft.poseidon.config.constraint.Min;
import com.legacyminecraft.poseidon.config.constraint.Positive;
import com.legacyminecraft.poseidon.config.constraint.PositiveOrZero;
import com.legacyminecraft.poseidon.config.transformation.global.GlobalConfigTransformations;
import com.legacyminecraft.poseidon.config.type.Duration;
import org.bukkit.ChatColor;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.jspecify.annotations.Nullable;
import org.slf4j.event.Level;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.PostProcess;

import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.legacyminecraft.poseidon.config.PoseidonConfigurations.CONFIG_FOLDER;
import static com.legacyminecraft.poseidon.config.PoseidonConfigurations.GLOBAL_CONFIG_FILE_NAME;

@ConfigSerializable
public final class PoseidonGlobalConfig {

    private static final String HEADER = """
        This is the global configuration file for Poseidon.
        As you can see, there's a lot to configure. Some options may impact gameplay, so use
        with caution, and make sure you know what each option does before configuring.

        If you need help with the configuration or have any questions related to Poseidon,
        join us in our Discord or check the wiki page.

        Wiki: https://github.com/legacyminecraft/Project-Poseidon-V2/wiki
        Discord: https://discord.gg/FwKg676""";

    private static final Path PATH;
    private static final YamlConfigurationLoader LOADER;

    public static boolean isFirstLoad = false;

    private static volatile @Nullable PoseidonGlobalConfig instance;

    static {
        PATH = Paths.get(CONFIG_FOLDER).resolve(GLOBAL_CONFIG_FILE_NAME);
        LOADER = PoseidonConfigurations.createLoaderBuilder()
                .path(PATH)
                .defaultOptions(opt -> opt.header(HEADER))
                .build();
    }

    public static PoseidonGlobalConfig getInstance() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static synchronized void load() {
        isFirstLoad = Files.notExists(PATH);

        try {
            ConfigurationNode node = LOADER.load();
            if (!isFirstLoad) {
                GlobalConfigTransformations.apply(node);
            }
            instance = node.require(PoseidonGlobalConfig.class);
            save();
        } catch (ConfigurateException e) {
            throw new RuntimeException(e);
        }
    }

    public static synchronized void save() {
        try {
            LOADER.save(LOADER.createNode().set(instance));
        } catch (ConfigurateException e) {
            throw new RuntimeException(e);
        }
    }

    @Comment("The version of this configuration file. Used for automatic migrations, do not change this.")
    public int version = GlobalConfigTransformations.LATEST_VERSION;

    @Comment("Checks for new releases on GitHub and notifies about them.")
    public UpdateNotifier updateNotifier;

    @ConfigSerializable
    public static final class UpdateNotifier {
        @Comment("Whether to check for new releases. Requires a restart to take effect.")
        public boolean enabled = true;

        @Comment("The GitHub repository to check for new releases, in the format 'owner/repository'.")
        public String githubRepository = "legacyminecraft/Project-Poseidon-V2";

        @Comment("The time between two checks. Requires a restart to take effect.")
        public Duration interval = Duration.of("6h");

        @Comment("""
            Whether to notify players with the permission 'poseidon.update.notify' about a new release
            when they join.""")
        public boolean notifyOnJoin = true;
    }

    @Comment("""
        Settings for the console and log files.
        All of these except 'redacted-commands' require a restart to take effect.""")
    public Logging logging;

    @ConfigSerializable
    public static final class Logging {
        @Comment("""
            The minimum level a message must have to be logged.
            Possible values: ERROR, WARN, INFO, DEBUG, TRACE""")
        public Level level = Level.INFO;

        @Comment("""
            The Logback pattern used to format messages in the console.
            See https://logback.qos.ch/manual/layouts.html#ClassicPatternLayout""")
        public String consolePattern = "[%d{HH:mm:ss} %level]: %msg%n";

        @Comment("The Logback pattern used to format messages in the log file.")
        public String filePattern = "[%d{yyyy-MM-dd HH:mm:ss}] [%thread/%level]: %msg%n";

        @Comment("The file to write the log to. Not used if 'rolling-log-file' is enabled.")
        public String file = "server.log";

        @Comment("Archives the log file periodically instead of writing everything to a single file.")
        public RollingLogFile rollingLogFile;

        @ConfigSerializable
        public static final class RollingLogFile {
            @Comment("Whether to use a rolling log file.")
            public boolean enabled = false;

            @Comment("The file to write the current log to.")
            public String latestFile = "logs/latest.log";

            @Comment("""
                The name pattern of archived log files. The date format determines how often the log is archived,
                e.g. 'yyyy-MM-dd' for once per day. Files are compressed if the name ends with '.gz' or '.zip'.""")
            public String fileNamePattern = "logs/%d{yyyy-MM-dd}.log.gz";

            @Comment("""
                The maximum number of archive periods (e.g. days) to keep log files for. Older files are deleted.
                Set to 0 to keep all files.""")
            @Min(0)
            public int maxHistory = 0;

            @Comment("""
                Whether to also delete outdated log files when the server starts.
                Has no effect if 'max-history' is 0.""")
            public boolean cleanHistoryOnStart = true;
        }

        @Comment("""
            Commands that should not be logged in plain text, e.g. because they contain passwords.
            Each entry is a case-insensitive regular expression that is searched for in the command
            without its leading slash.""")
        public List<String> redactedCommands = List.of();

        @PostProcess
        private void postProcess() {
            if (isFirstLoad) {
                this.redactedCommands = List.of(
                        "^authme changepassword .*",
                        "^authme register .*",
                        "^changepass .*",
                        "^changepassword .*",
                        "^changepw .*",
                        "^cpw .*",
                        "^l .*",
                        "^login .*",
                        "^reg .*",
                        "^register .*",
                        "^unregister .*",
                        "^xauth changepass .*",
                        "^xauth changepassword .*",
                        "^xauth changepw .*",
                        "^xauth cpw .*",
                        "^xauth register .*"
                );
            }
        }
    }

    @Comment("Settings that affect the performance of the server.")
    public Performance performance;

    @ConfigSerializable
    public static final class Performance {
        @Comment("Monitors the server thread and detects when it has stopped responding.")
        public Watchdog watchdog;

        @ConfigSerializable
        public static final class Watchdog {
            @Comment("Whether to enable the watchdog.")
            public boolean enabled = true;

            @Comment("""
                The time without a completed tick after which the server process is killed.
                The server still tries to save its data before exiting, but this may not succeed.""")
            public Duration killServerAfter = Duration.of("120s");

            @Comment("Logs what the server thread is doing when it is not responding, to help find the cause.")
            public ThreadDumps threadDumps;

            @ConfigSerializable
            public static final class ThreadDumps {
                @Comment("Whether to log a thread dump before the server is killed.")
                public boolean enabled = true;

                @Comment("The time without a completed tick after which the thread dump is logged.")
                public Duration dumpThreadAfter = Duration.of("10s");
            }
        }

        @Comment("Settings for the main tick loop.")
        public TickLoop tickLoop;

        @ConfigSerializable
        public static final class TickLoop {
            @Comment("""
                If the server falls behind, it runs ticks as fast as possible to catch up.
                If it is behind by more than this time, the missed ticks are skipped instead.""")
            public Duration sprintUntilTimeBehind = Duration.of("2s");
        }

        @Comment("Loads, generates and saves chunks on separate threads instead of the server thread.")
        public ChunkSystem chunkSystem;

        @ConfigSerializable
        public static final class ChunkSystem {
            @Comment("Whether to enable the asynchronous chunk system. Requires a restart to take effect.")
            public boolean enabled = false;

            @Comment("""
                The number of threads used to load and generate chunks. Requires a restart to take effect.
                Set to 0 to use half of the available processors, but at least 1 and at most 4 threads.""")
            @PositiveOrZero
            public int workerThreads = 0;

            @Comment("""
                The maximum time per tick to spend on adding finished chunks to each world.
                At least one finished chunk is always added, and time left at the end of a tick is used as well.""")
            public Duration maxFinalizationTimePerTick = Duration.of("10ms");
        }
    }

    @Comment("Settings for connections and packets.")
    public Network network;

    @ConfigSerializable
    public static final class Network {
        @Comment("""
            The time without receiving any data after which a connection is closed.
            Only applies to new connections.""")
        public Duration timeout = Duration.of("30000ms");

        @Comment("Limits how often the same IP address can connect. Local (loopback) addresses are never throttled.")
        public ConnectionThrottling connectionThrottling;

        @ConfigSerializable
        public static final class ConnectionThrottling {
            @Comment("Whether to enable connection throttling.")
            public boolean enabled = true;

            @Comment("""
                The time after which the connection count of an address is reset, starting with its first connection.
                Requires a restart to take effect.""")
            public Duration interval = Duration.of("5000ms");

            @Comment("""
                The number of connections an address can make within the interval before further ones are refused.
                Requires a restart to take effect.""")
            @Positive
            public int threshold = 1;

            @Comment("IP addresses that are never throttled, e.g. the address of a proxy.")
            public List<InetAddress> excludedAddresses;
        }

        @Comment("""
            Handles connections using Netty instead of separate threads for each connection.
            All of these settings require a restart to take effect.""")
        public NettyIo nettyIo;

        @ConfigSerializable
        public static final class NettyIo {
            @Comment("Whether to use Netty.")
            public boolean enabled = false;

            @Comment("""
                Whether to use the faster native transport of the operating system (epoll on Linux, kqueue on macOS)
                if it is available.""")
            public boolean useNativeTransport = true;

            @Comment("The number of threads used to handle connections.")
            @Positive
            public int threads = 4;
        }

        @Comment("Allows players to connect through a proxy that forwards their player data, e.g. BungeePoseidon.")
        public ProxySupport proxySupport;

        @ConfigSerializable
        public static final class ProxySupport {
            private static final String RANDOM_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

            @Comment("Whether to accept connections from a proxy.")
            public boolean enabled = false;

            @Comment("""
                Whether to reject players who do not connect through a proxy.
                Has no effect if proxy support is disabled.""")
            public boolean proxyRequiredToConnect = true;

            @Comment("""
                The secret used to verify forwarded player data. Must be the same as on the proxy.
                Anyone who knows it can join as any player, so do not share it.""")
            public String secret = "changeme";

            @PostProcess
            private void postProcess() {
                if (isFirstLoad) {
                    this.secret = new SecureRandom().ints(0, RANDOM_CHARS.length())
                            .limit(20)
                            .mapToObj(RANDOM_CHARS::charAt)
                            .map(String::valueOf)
                            .collect(Collectors.joining());
                }
            }
        }

        @Comment("""
            Implements the server list ping protocol of modern Minecraft versions,
            which allows server lists to display the status of this server.""")
        public PingProtocol pingProtocol;

        @ConfigSerializable
        public static final class PingProtocol {
            @Comment("Whether to respond to server list pings.")
            public boolean enabled = false;

            @Comment("""
                The message to display in the server list. Color codes can be used with '&'.
                Requires a restart to take effect.""")
            public String motd = "A Minecraft Server";

            @Comment("Whether to include the names and UUIDs of some online players in the response.")
            public boolean sendPlayerSample = true;

            @Comment("The maximum number of players to include in the player sample.")
            @Positive
            public int maxSampleSize = 10;

            @PostProcess
            private void postProcess() {
                this.motd = ChatColor.translateAlternateColorCodes('&', this.motd);
            }
        }

        @Comment("Disconnects players who send too many packets.")
        public PacketRateLimiting packetRateLimiting;

        @ConfigSerializable
        public static final class PacketRateLimiting {
            @Comment("Whether to enable packet rate limiting.")
            public boolean enabled = true;

            @Comment("The maximum number of packets a player can send within the interval.")
            @Positive
            public int maxPacketRate = 500;

            @Comment("The time after which the packet count of a player is reset.")
            public Duration interval = Duration.of("7s");
        }

        @Comment("""
            The compression level of chunk packets, from 0 (no compression) to 9 (best compression).
            Higher levels reduce network usage, but increase CPU usage.""")
        @Min(0)
        @Max(9)
        public int chunkPacketCompressionLevel = 6;

        @Comment("""
            The maximum number of chunks to send to each player per tick.
            Higher values make chunks appear faster, but increase network and CPU usage.""")
        @Positive
        public int maxChunkPacketsPerTick = 3;
    }

    @Comment("Settings for authenticating players.")
    public Sessions sessions;

    @ConfigSerializable
    public static final class Sessions {
        @Comment("""
            The URL used to verify the session of a player.
            The parameters 'username' and 'serverId' are appended to it.""")
        public String verifySessionUrl = "https://sessionserver.mojang.com/session/minecraft/hasJoined";

        @Comment("""
            Authenticates players on an offline mode server if their client indicates that it supports this.
            Other players can still join without authentication. Has no effect in online mode.""")
        public HybridAuth hybridAuth;

        @ConfigSerializable
        public static final class HybridAuth {
            @Comment("Whether to enable hybrid authentication.")
            public boolean enabled = true;

            @Comment("""
                Whether to kick players who request hybrid authentication, but whose session could not be verified.
                If disabled, they can join unauthenticated.""")
            public boolean kickOnInvalidHybridSession = true;
        }
    }

    @Comment("Settings for player profiles, which consist of a name and a UUID.")
    public Profiles profiles;

    @ConfigSerializable
    public static final class Profiles {
        @Comment("""
            The method used to look up the profile of a joining player.
            GET: Uses 'lookup-by-name-url'.
            POST: Uses 'lookup-bulk-by-name-url'.""")
        public LookupMethod lookupMethod = LookupMethod.GET;

        @Comment("The URL used to look up a profile by name. {name} is replaced with the name of the player.")
        public String lookupByNameUrl = "https://api.minecraftservices.com/minecraft/profile/lookup/name/{name}";

        @Comment("The URL used to look up a profile by UUID. {uuid} is replaced with the UUID without dashes.")
        public String lookupByIdUrl = "https://api.minecraftservices.com/minecraft/profile/lookup/{uuid}";

        @Comment("The URL used to look up multiple profiles by name at once.")
        public String lookupBulkByNameUrl = "https://api.minecraftservices.com/minecraft/profile/lookup/bulk/byname";

        @Comment("""
            Whether players whose name does not belong to an online account can join.
            Their UUID is generated from their name.""")
        public boolean allowOfflineAccounts = true;

        @Comment("""
            Whether to prefix the names of players without an online account with a dot.
            This prevents conflicts if an online account with the same name is created later.""")
        public boolean prefixOfflineUsernames = false;

        @Comment("""
            Whether to generate the UUIDs of offline accounts from the plain, case-sensitive name.
            If disabled, 'OfflinePlayer:' followed by the lowercase name is used.
            Changing this changes the UUIDs of all offline accounts, so they may lose their player data.""")
        public boolean useLegacyUuidGeneration = false;

        @Comment("The time after which a cached profile expires and has to be looked up again.")
        public Duration invalidateCachedProfilesAfter = Duration.of("30d");

        @Comment("""
            What to do if the casing of a player's name differs from the one of their online account.
            KEEP: Lets the player join with the name they provided.
            CORRECT: Lets the player join with the name of their online account.
            REJECT: Disconnects the player.""")
        public WrongNameCasingHandlingMode handleWrongNameCasing = WrongNameCasingHandlingMode.KEEP;

        public enum LookupMethod {
            GET,
            POST
        }

        public enum WrongNameCasingHandlingMode {
            KEEP,
            CORRECT,
            REJECT
        }
    }

    @Comment("Settings for the use of UUIDs.")
    public UuidSupport uuidSupport;

    @ConfigSerializable
    public static final class UuidSupport {
        @Comment("""
            Whether to name player data files after the UUID of a player instead of their name.
            If enabled, existing files are converted when a player joins.""")
        public boolean storePlayerDataByUuid = true;
    }

    @Comment("Restricts the names players can join with.")
    public NameValidation nameValidation;

    @ConfigSerializable
    public static final class NameValidation {
        @Comment("Whether to validate player names.")
        public boolean enabled = true;

        @Comment("The minimum length of a name, from 1 to 16.")
        @Min(1)
        @Max(16)
        public int minimumLength = 3;

        @Comment("""
            The maximum length of a name, from 1 to 16.
            The prefix added by 'prefix-offline-usernames' counts towards the length.""")
        @Min(1)
        @Max(16)
        public int maximumLength = 16;

        @Comment("""
            The regular expression a name must fully match.
            The prefix added by 'prefix-offline-usernames' is ignored.""")
        public Pattern allowedCharacters = Pattern.compile("[A-Za-z0-9_]*");
    }

    @Comment("Settings for built-in commands.")
    public Commands commands;

    @ConfigSerializable
    public static final class Commands {
        @Comment("""
            Additional names for commands. Each alias runs all commands in its list, without a leading slash.
            An alias with the name of an existing command replaces it, and an empty list disables that command.
            Requires a restart to take effect.""")
        public Map<String, List<String>> aliases = Map.of();

        @Comment("The names of plugins to hide from the /plugins and /version commands. Names are case-sensitive.")
        public List<String> hiddenPlugins = List.of();

        @PostProcess
        private void postProcess() {
            if (isFirstLoad) {
                this.aliases = Map.of("icanhasbukkit", List.of("version"));
            }
        }
    }

    @Comment("Settings for plugins.")
    public Plugins plugins;

    @ConfigSerializable
    public static final class Plugins {
        @Comment("""
            The folder inside the plugins folder from which updated plugin files are installed.
            Updates are installed when the server starts.""")
        public String updateFolder = "update";

        @Comment("""
            The plugins that generate worlds, as a map of world names to generators.
            A generator has the format 'PluginName' or 'PluginName:id'. Other worlds use the built-in generator.
            The plugin must be loaded on startup (load: STARTUP) to generate the main world and its nether.
            Only affects newly generated chunks. Requires a restart to take effect.""")
        public Map<String, String> worldGenerators = Map.of();
    }

    @Comment("Miscellaneous settings.")
    public Misc misc;

    @ConfigSerializable
    public static final class Misc {
        @Comment("""
            The file in which custom permissions are defined.
            Requires a restart to take effect.""")
        public String permissionsFile = "permissions.yml";
    }
}
