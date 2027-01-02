package com.legacyminecraft.poseidon;

import com.legacyminecraft.poseidon.config.PoseidonGlobalConfig;
import com.legacyminecraft.poseidon.network.connection.ConnectionThrottle;
import com.legacyminecraft.poseidon.network.connection.PacketRateLimiter;
import com.legacyminecraft.poseidon.network.connection.PingCalculator;
import com.legacyminecraft.poseidon.network.protocol.ProtocolManagerImpl;
import com.legacyminecraft.poseidon.network.proxy.ForwardedPlayerDataListener;
import com.legacyminecraft.poseidon.network.proxy.PlayerDataForwarding;
import com.legacyminecraft.poseidon.performance.TickRateManager;
import com.legacyminecraft.poseidon.performance.WatchdogThread;
import com.legacyminecraft.poseidon.profile.ProfileCache;
import com.legacyminecraft.poseidon.profile.ProfileService;
import com.legacyminecraft.poseidon.service.ServiceClient;
import com.legacyminecraft.poseidon.session.SessionService;
import com.legacyminecraft.poseidon.util.InternalBukkitAccess;
import com.legacyminecraft.poseidon.version.PoseidonBuildInformation;
import com.legacyminecraft.poseidon.version.PoseidonUpdateNotifier;
import com.legacyminecraft.poseidon.world.chunk.ChunkSystem;
import org.bukkit.Bukkit;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.util.permissions.DefaultPermissions;

public final class PoseidonServer {

    private final PoseidonBuildInformation buildInformation;
    private final PoseidonUpdateNotifier updateNotifier;
    private final ProfileCache profileCache;
    private final ServiceClient serviceClient;
    private final ProfileService profileService;
    private final SessionService sessionService;
    private final TickRateManager tickRateManager;
    private final WatchdogThread watchdogThread;
    private final ConnectionThrottle connectionThrottle;
    private final ProtocolManagerImpl protocolManager;
    private final ChunkSystem chunkSystem;

    public PoseidonServer() {
        this.buildInformation = new PoseidonBuildInformation();
        this.profileCache = new ProfileCache();
        this.serviceClient = new ServiceClient();
        this.updateNotifier = new PoseidonUpdateNotifier(this.serviceClient, this.buildInformation);
        this.profileService = new ProfileService(this.serviceClient);
        this.sessionService = new SessionService(this.serviceClient);
        this.tickRateManager = new TickRateManager();
        this.watchdogThread = new WatchdogThread(Thread.currentThread());
        this.connectionThrottle = new ConnectionThrottle();
        this.protocolManager = new ProtocolManagerImpl();
        PoseidonGlobalConfig.Performance.ChunkSystem chunkSystemConfig = Poseidon.getConfig().performance.chunkSystem;
        this.chunkSystem = new ChunkSystem(chunkSystemConfig.enabled, chunkSystemConfig.workerThreads);
    }

    public void initialize() {
        getProfileCache().load();
        getProtocolManager().registerDefaults();
        Bukkit.getPluginManager().registerEvents(PacketRateLimiter.LISTENER, InternalBukkitAccess.INSTANCE);
        Bukkit.getPluginManager().registerEvents(PingCalculator.LISTENER, InternalBukkitAccess.INSTANCE);
        Bukkit.getMessenger().registerIncomingPluginChannel(InternalBukkitAccess.INSTANCE,
                PlayerDataForwarding.CHANNEL, ForwardedPlayerDataListener.INSTANCE);
        DefaultPermissions.registerPermission(
                "poseidon.anticheat.anti-xray.exempt",
                "Makes a player exempt from the server's anti-xray obfuscation",
                PermissionDefault.OP);
        DefaultPermissions.registerPermission(
                "poseidon.anticheat.quick-movement-flagging.exempt",
                "Makes a player exempt from the server's quick movement flagging",
                PermissionDefault.OP);
        DefaultPermissions.registerPermission(
                "poseidon.anticheat.wrong-movement-flagging.exempt",
                "Makes a player exempt from the server's wrong movement flagging",
                PermissionDefault.OP);
        DefaultPermissions.registerPermission(
                "poseidon.anticheat.flight-flagging.exempt",
                "Makes a player exempt from the server's flight flagging",
                PermissionDefault.OP);
        DefaultPermissions.registerPermission(
                "poseidon.update.notify",
                "Allows a player to receive notifications about new releases",
                PermissionDefault.OP);
    }

    public void postInitialize() {
        getWatchdogThread().start();
        getUpdateNotifier().start();
    }

    public void shutdown() {
        getChunkSystem().shutdown();
        getProfileCache().save();
        getUpdateNotifier().shutdown();
    }

    public PoseidonBuildInformation getBuildInformation() {
        return this.buildInformation;
    }

    public PoseidonUpdateNotifier getUpdateNotifier() {
        return this.updateNotifier;
    }

    public ProfileCache getProfileCache() {
        return this.profileCache;
    }

    public ServiceClient getServiceClient() {
        return this.serviceClient;
    }

    public ProfileService getProfileService() {
        return this.profileService;
    }

    public SessionService getSessionService() {
        return this.sessionService;
    }

    public TickRateManager getTickRateManager() {
        return this.tickRateManager;
    }

    public WatchdogThread getWatchdogThread() {
        return this.watchdogThread;
    }

    public ConnectionThrottle getConnectionThrottle() {
        return this.connectionThrottle;
    }

    public ProtocolManagerImpl getProtocolManager() {
        return this.protocolManager;
    }

    public ChunkSystem getChunkSystem() {
        return this.chunkSystem;
    }
}
