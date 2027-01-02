package com.legacyminecraft.poseidon.network.connection;

import com.google.common.base.Preconditions;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import com.legacyminecraft.poseidon.network.login.LoginState;
import com.legacyminecraft.poseidon.network.ping.ServerListPingHandler;
import com.legacyminecraft.poseidon.network.protocol.OutboundPacket;
import com.legacyminecraft.poseidon.network.proxy.ForwardedPlayerData;
import com.legacyminecraft.poseidon.network.proxy.PlayerDataForwarding;
import com.legacyminecraft.poseidon.profile.MinecraftProfile;
import net.minecraft.server.NetHandler;
import net.minecraft.server.NetServerHandler;
import net.minecraft.server.Packet250PluginMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerUnregisterChannelEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.StandardMessenger;
import org.jspecify.annotations.Nullable;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

public abstract class AbstractPlayerConnection implements PlayerConnection, INetworkManager {

    private final AtomicBoolean authenticated = new AtomicBoolean(false);
    private final AtomicBoolean proxyConnection = new AtomicBoolean(false);
    private final AtomicBoolean supportsMessaging = new AtomicBoolean(false);
    private final Set<String> channels = ConcurrentHashMap.newKeySet();
    private final PacketRateLimiter packetRateLimiter = new PacketRateLimiter(this);
    private final PingCalculator pingCalculator = new PingCalculator();

    private volatile LoginState loginState = LoginState.INITIAL;
    private @Nullable MinecraftProfile forwardedProfile;
    private @Nullable ServerListPingHandler pingHandler;
    private byte connectionFlags;
    private String handshakeName = "";

    public abstract NetHandler getNetHandler();

    @Override
    public @Nullable Player getPlayer() {
        return getNetHandler() instanceof NetServerHandler netServerHandler ? netServerHandler.getPlayer() : null;
    }

    @Override
    public abstract void sendPacket(OutboundPacket packet);

    @Override
    public void sendPluginMessage(Plugin source, String channel, byte[] message) {
        StandardMessenger.validatePluginMessage(Bukkit.getMessenger(), source, channel, message);

        if (this.channels.contains(channel)) {
            sendPacket(new Packet250PluginMessage(channel, message));
        }
    }

    public void enablePluginMessaging() {
        this.supportsMessaging.compareAndSet(false, true);
    }

    @Override
    public Set<String> getListeningPluginChannels() {
        return Set.copyOf(this.channels);
    }

    public void addChannel(String channel) {
        Preconditions.checkState(this.channels.size() < 128, "Cannot register channel. Too many channels registered!");
        StandardMessenger.validateChannel(channel);
        if (this.channels.add(channel)) {
            Player player = getPlayer();
            if (player != null) {
                Bukkit.getPluginManager().callEvent(new PlayerRegisterChannelEvent(player, channel));
            }
        }
    }

    public void removeChannel(String channel) {
        StandardMessenger.validateChannel(channel);
        if (this.channels.remove(channel)) {
            Player player = getPlayer();
            if (player != null) {
                Bukkit.getPluginManager().callEvent(new PlayerUnregisterChannelEvent(player, channel));
            }
        }
    }

    public void sendSupportedChannels() {
        if (this.supportsMessaging.get()) {
            Set<String> channels = Bukkit.getMessenger().getIncomingChannels().stream()
                    .filter(channel -> !channel.equals(PlayerDataForwarding.CHANNEL))
                    .collect(Collectors.toSet());

            // Send the list even if it is empty, so that the client knows that the server supports plugin messaging
            ByteArrayDataOutput output = ByteStreams.newDataOutput();
            for (String channel : channels) {
                output.write(channel.getBytes(StandardCharsets.UTF_8));
                output.write(0);
            }
            sendPacket(new Packet250PluginMessage(Packet250PluginMessage.REGISTER_CHANNEL, output.toByteArray()));
        }
    }

    @Override
    public void disconnect(String message) {
        Preconditions.checkArgument(message != null, "message cannot be null");
        getNetHandler().disconnect(message);
    }

    @Override
    public boolean isConnected() {
        return getNetHandler().isConnected();
    }

    @Override
    public byte getConnectionFlags() {
        return this.connectionFlags;
    }

    public void setConnectionFlags(byte connectionFlags) {
        this.connectionFlags = connectionFlags;
    }

    public String getHandshakeName() {
        return this.handshakeName;
    }

    public void setHandshakeName(String handshakeName) {
        Preconditions.checkArgument(handshakeName != null, "handshakeName cannot be null");
        this.handshakeName = handshakeName;
    }

    @Override
    public long getHandshakeFlags() {
        String[] tokens = this.handshakeName.split(";");
        // tokens[0] is the username; the first token after it that is a base 36 mask of at most 12 digits (62 bits) is the flags.
        // Longer named tokens that other clients append are never read as a mask
        if (tokens.length != 2) {
            return 0L;
        }

        String mask = tokens[1];
        if (mask.isEmpty() || mask.length() > 12) {
            return 0L;
        }

        try {
            return Long.parseLong(mask, 36);
        } catch (NumberFormatException _) {
            return 0L;
        }
    }

    @Override
    public boolean hasHandshakeFlag(int bit) {
        return bit >= 0 && bit < 62 && (getHandshakeFlags() & (1L << bit)) != 0;
    }

    public boolean isAuthenticated() {
        return this.authenticated.get();
    }

    public void setAuthenticated(boolean authenticated) {
        this.authenticated.set(authenticated);
    }

    @Override
    public boolean isProxyConnection() {
        return this.proxyConnection.get();
    }

    @Override
    public abstract InetSocketAddress getRawAddress();

    @Override
    public abstract InetSocketAddress getClientAddress();

    @Override
    public int getPing() {
        return this.pingCalculator.getPing();
    }

    public abstract void setClientAddress(InetSocketAddress address);

    public void receivedPlayerData(ForwardedPlayerData playerData) {
        if (this.proxyConnection.compareAndSet(false, true)) {
            setClientAddress(new InetSocketAddress(playerData.address(), getRawAddress().getPort()));
            this.forwardedProfile = playerData.profile();
            setAuthenticated(playerData.authenticated());
        }
    }

    public Optional<MinecraftProfile> getForwardedProfile() {
        return Optional.ofNullable(this.forwardedProfile);
    }

    public LoginState getLoginState() {
        return this.loginState;
    }

    public void setLoginState(LoginState newState) {
        Preconditions.checkArgument(newState != null, "newState cannot be null");
        this.loginState = newState;
    }

    public @Nullable ServerListPingHandler getPingHandler() {
        return this.pingHandler;
    }

    public ServerListPingHandler enablePingProtocol() {
        ServerListPingHandler pingHandler = new ServerListPingHandler(getClientAddress());
        this.pingHandler = pingHandler;
        return pingHandler;
    }

    public PacketRateLimiter getPacketRateLimiter() {
        return this.packetRateLimiter;
    }

    public PingCalculator getPingCalculator() {
        return this.pingCalculator;
    }
}
