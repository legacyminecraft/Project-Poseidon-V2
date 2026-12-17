package com.legacyminecraft.poseidon.network.protocol;

import com.google.common.base.Preconditions;
import com.legacyminecraft.poseidon.network.protocol.codec.PacketCodec;
import com.legacyminecraft.poseidon.network.protocol.codec.PacketDecoder;
import com.legacyminecraft.poseidon.network.protocol.codec.PacketEncoder;
import net.minecraft.server.Packet0KeepAlive;
import net.minecraft.server.Packet100OpenWindow;
import net.minecraft.server.Packet101CloseWindow;
import net.minecraft.server.Packet102WindowClick;
import net.minecraft.server.Packet103SetSlot;
import net.minecraft.server.Packet104WindowItems;
import net.minecraft.server.Packet105CraftProgressBar;
import net.minecraft.server.Packet106Transaction;
import net.minecraft.server.Packet10Flying;
import net.minecraft.server.Packet11PlayerPosition;
import net.minecraft.server.Packet12PlayerLook;
import net.minecraft.server.Packet130UpdateSign;
import net.minecraft.server.Packet131;
import net.minecraft.server.Packet13PlayerLookMove;
import net.minecraft.server.Packet14BlockDig;
import net.minecraft.server.Packet15Place;
import net.minecraft.server.Packet16BlockItemSwitch;
import net.minecraft.server.Packet17;
import net.minecraft.server.Packet18ArmAnimation;
import net.minecraft.server.Packet19EntityAction;
import net.minecraft.server.Packet1Login;
import net.minecraft.server.Packet200Statistic;
import net.minecraft.server.Packet20NamedEntitySpawn;
import net.minecraft.server.Packet21PickupSpawn;
import net.minecraft.server.Packet22Collect;
import net.minecraft.server.Packet23VehicleSpawn;
import net.minecraft.server.Packet24MobSpawn;
import net.minecraft.server.Packet250PluginMessage;
import net.minecraft.server.Packet255KickDisconnect;
import net.minecraft.server.Packet25EntityPainting;
import net.minecraft.server.Packet28EntityVelocity;
import net.minecraft.server.Packet29DestroyEntity;
import net.minecraft.server.Packet2Handshake;
import net.minecraft.server.Packet30Entity;
import net.minecraft.server.Packet31RelEntityMove;
import net.minecraft.server.Packet32EntityLook;
import net.minecraft.server.Packet33RelEntityMoveLook;
import net.minecraft.server.Packet34EntityTeleport;
import net.minecraft.server.Packet38EntityStatus;
import net.minecraft.server.Packet39AttachEntity;
import net.minecraft.server.Packet3Chat;
import net.minecraft.server.Packet40EntityMetadata;
import net.minecraft.server.Packet4UpdateTime;
import net.minecraft.server.Packet50PreChunk;
import net.minecraft.server.Packet51MapChunk;
import net.minecraft.server.Packet52MultiBlockChange;
import net.minecraft.server.Packet53BlockChange;
import net.minecraft.server.Packet54PlayNoteBlock;
import net.minecraft.server.Packet5EntityEquipment;
import net.minecraft.server.Packet60Explosion;
import net.minecraft.server.Packet61;
import net.minecraft.server.Packet6SpawnPosition;
import net.minecraft.server.Packet70Bed;
import net.minecraft.server.Packet71Weather;
import net.minecraft.server.Packet7UseEntity;
import net.minecraft.server.Packet8UpdateHealth;
import net.minecraft.server.Packet9Respawn;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.EOFException;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ProtocolManagerImpl implements ProtocolManager {

    private static final Logger log = LoggerFactory.getLogger(ProtocolManagerImpl.class);

    private final Map<Class<? extends OutboundPacket>, OutboundRegistration<?>> outboundRegistrations = new ConcurrentHashMap<>();
    private final Map<Integer, InboundRegistration<?>> inboundRegistrations = new ConcurrentHashMap<>();

    private record OutboundRegistration<P extends OutboundPacket>(
            @Nullable Plugin plugin,
            int packetId,
            PacketEncoder<P> packetEncoder) {
    }

    private record InboundRegistration<P extends InboundPacket>(
            @Nullable Plugin plugin,
            Class<P> packetClass,
            PacketDecoder<P> packetDecoder) {
    }

    @Override
    public <P extends OutboundPacket> boolean registerOutboundPacket(
            Plugin plugin,
            int packetId,
            Class<P> packetClass,
            PacketEncoder<P> packetEncoder) {
        checkPlugin(plugin);
        return internalRegisterOutbound(plugin, packetId, packetClass, packetEncoder);
    }

    private <P extends OutboundPacket> boolean internalRegisterOutbound(
            @Nullable Plugin plugin,
            int packetId,
            Class<P> packetClass,
            PacketEncoder<P> packetEncoder) {
        Preconditions.checkArgument(packetClass != null, "packetClass cannot be null");
        Preconditions.checkArgument(packetEncoder != null, "packetEncoder cannot be null");
        Preconditions.checkArgument(packetId >= 0 && packetId <= 255, "packetId must be between 0 and 255");

        synchronized (this) {
            if (checkUniqueOutbound(packetId, packetClass)) {
                this.outboundRegistrations.put(packetClass, new OutboundRegistration<>(plugin, packetId, packetEncoder));
                return true;
            }
            return false;
        }
    }

    @Override
    public <P extends InboundPacket> boolean registerInboundPacket(
            Plugin plugin,
            int packetId,
            Class<P> packetClass,
            PacketDecoder<P> packetDecoder) {
        checkPlugin(plugin);
        return internalRegisterInbound(plugin, packetId, packetClass, packetDecoder);
    }

    private <P extends InboundPacket> boolean internalRegisterInbound(
            @Nullable Plugin plugin,
            int packetId,
            Class<P> packetClass,
            PacketDecoder<P> packetDecoder) {
        Preconditions.checkArgument(packetClass != null, "packetClass cannot be null");
        Preconditions.checkArgument(packetDecoder != null, "packetDecoder cannot be null");
        Preconditions.checkArgument(packetId >= 0 && packetId <= 255, "packetId must be between 0 and 255");

        synchronized (this) {
            if (checkUniqueInbound(packetId, packetClass)) {
                this.inboundRegistrations.put(packetId, new InboundRegistration<>(plugin, packetClass, packetDecoder));
                return true;
            }
            return false;
        }
    }

    @Override
    public <P extends DuplexPacket> boolean registerDuplexPacket(
            Plugin plugin,
            int packetId,
            Class<P> packetClass,
            PacketCodec<P> packetCodec) {
        checkPlugin(plugin);
        return internalRegisterDuplex(plugin, packetId, packetClass, packetCodec);
    }

    private <P extends DuplexPacket> boolean internalRegisterDuplex(
            @Nullable Plugin plugin,
            int packetId,
            Class<P> packetClass,
            PacketCodec<P> packetCodec) {
        Preconditions.checkArgument(packetClass != null, "packetClass cannot be null");
        Preconditions.checkArgument(packetCodec != null, "packetCodec cannot be null");
        Preconditions.checkArgument(packetId >= 0 && packetId <= 255, "packetId must be between 0 and 255");

        synchronized (this) {
            if (checkUniqueOutbound(packetId, packetClass) && checkUniqueInbound(packetId, packetClass)) {
                this.outboundRegistrations.put(packetClass, new OutboundRegistration<>(plugin, packetId, packetCodec));
                this.inboundRegistrations.put(packetId, new InboundRegistration<>(plugin, packetClass, packetCodec));
                return true;
            }
            return false;
        }
    }

    private static void checkPlugin(Plugin plugin) {
        Preconditions.checkArgument(plugin != null, "plugin cannot be null");
        if (!plugin.isEnabled()) {
            throw new IllegalPluginAccessException("Plugin attempted to register packet while not enabled");
        }
    }

    private boolean checkUniqueOutbound(int packetId, Class<? extends OutboundPacket> packetClass) {
        for (Map.Entry<Class<? extends OutboundPacket>, OutboundRegistration<?>> entry : this.outboundRegistrations.entrySet()) {
            if (entry.getKey().equals(packetClass) || entry.getValue().packetId() == packetId) {
                return false;
            }
        }
        return true;
    }

    private boolean checkUniqueInbound(int packetId, Class<? extends InboundPacket> packetClass) {
        for (Map.Entry<Integer, InboundRegistration<?>> entry : this.inboundRegistrations.entrySet()) {
            if (entry.getKey().equals(packetId) || entry.getValue().packetClass().equals(packetClass)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public <P extends OutboundPacket> boolean unregisterOutboundPacket(Class<P> packetClass) {
        Preconditions.checkArgument(packetClass != null, "packetClass cannot be null");

        synchronized (this) {
            return internalUnregisterOutbound(packetClass);
        }
    }

    @Override
    public <P extends InboundPacket> boolean unregisterInboundPacket(Class<P> packetClass) {
        Preconditions.checkArgument(packetClass != null, "packetClass cannot be null");

        synchronized (this) {
            return internalUnregisterInbound(packetClass);
        }
    }

    @Override
    public <P extends DuplexPacket> boolean unregisterDuplexPacket(Class<P> packetClass) {
        Preconditions.checkArgument(packetClass != null, "packetClass cannot be null");

        synchronized (this) {
            boolean outbound = internalUnregisterOutbound(packetClass);
            boolean inbound = internalUnregisterInbound(packetClass);
            return outbound || inbound;
        }
    }

    @Override
    public void unregisterAll(Plugin plugin) {
        Preconditions.checkArgument(plugin != null, "plugin cannot be null");

        synchronized (this) {
            this.outboundRegistrations.values().removeIf(registration -> registration.plugin() == plugin);
            this.inboundRegistrations.values().removeIf(registration -> registration.plugin() == plugin);
        }
    }

    private <P extends OutboundPacket> boolean internalUnregisterOutbound(Class<P> packetClass) {
        return this.outboundRegistrations.remove(packetClass) != null;
    }

    private <P extends InboundPacket> boolean internalUnregisterInbound(Class<P> packetClass) {
        Iterator<Map.Entry<Integer, InboundRegistration<?>>> iterator = this.inboundRegistrations.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().packetClass().equals(packetClass)) {
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    public @Nullable InboundPacket decodePacket(DataInput input) throws IOException {
        Preconditions.checkArgument(input != null, "input cannot be null");

        try {
            int packetId = input.readUnsignedByte();
            InboundRegistration<?> registration = this.inboundRegistrations.get(packetId);
            if (registration == null) {
                log.info("Unknown inbound packet id: {}", packetId);
                return null;
            }
            return registration.packetDecoder().decode(input);
        } catch (EOFException _) {
            return null;
        }
    }

    public void encodePacket(OutboundPacket packet, DataOutput output) throws IOException {
        Preconditions.checkArgument(packet != null, "packet cannot be null");
        Preconditions.checkArgument(output != null, "output cannot be null");

        OutboundRegistration registration = this.outboundRegistrations.get(packet.getClass());
        if (registration == null) {
            throw new IllegalStateException("packet %s cannot be encoded because it has not been registered"
                    .formatted(packet.getClass().getName()));
        }
        output.writeByte(registration.packetId());
        registration.packetEncoder().encode(packet, output);
    }

    public void registerDefaults() {
        internalRegisterDuplex(null, 0, Packet0KeepAlive.class, Packet0KeepAlive.CODEC);
        internalRegisterDuplex(null, 1, Packet1Login.class, Packet1Login.CODEC);
        internalRegisterDuplex(null, 2, Packet2Handshake.class, Packet2Handshake.CODEC);
        internalRegisterDuplex(null, 3, Packet3Chat.class, Packet3Chat.CODEC);
        internalRegisterOutbound(null, 4, Packet4UpdateTime.class, Packet4UpdateTime.ENCODER);
        internalRegisterOutbound(null, 5, Packet5EntityEquipment.class, Packet5EntityEquipment.ENCODER);
        internalRegisterOutbound(null, 6, Packet6SpawnPosition.class, Packet6SpawnPosition.ENCODER);
        internalRegisterInbound(null, 7, Packet7UseEntity.class, Packet7UseEntity.DECODER);
        internalRegisterOutbound(null, 8, Packet8UpdateHealth.class, Packet8UpdateHealth.ENCODER);
        internalRegisterDuplex(null, 9, Packet9Respawn.class, Packet9Respawn.CODEC);
        internalRegisterDuplex(null, 10, Packet10Flying.class, Packet10Flying.CODEC);
        internalRegisterDuplex(null, 11, Packet11PlayerPosition.class, Packet11PlayerPosition.CODEC);
        internalRegisterDuplex(null, 12, Packet12PlayerLook.class, Packet12PlayerLook.CODEC);
        internalRegisterDuplex(null, 13, Packet13PlayerLookMove.class, Packet13PlayerLookMove.CODEC);
        internalRegisterInbound(null, 14, Packet14BlockDig.class, Packet14BlockDig.DECODER);
        internalRegisterInbound(null, 15, Packet15Place.class, Packet15Place.DECODER);
        internalRegisterInbound(null, 16, Packet16BlockItemSwitch.class, Packet16BlockItemSwitch.DECODER);
        internalRegisterOutbound(null, 17, Packet17.class, Packet17.ENCODER);
        internalRegisterDuplex(null, 18, Packet18ArmAnimation.class, Packet18ArmAnimation.CODEC);
        internalRegisterInbound(null, 19, Packet19EntityAction.class, Packet19EntityAction.DECODER);
        internalRegisterOutbound(null, 20, Packet20NamedEntitySpawn.class, Packet20NamedEntitySpawn.ENCODER);
        internalRegisterOutbound(null, 21, Packet21PickupSpawn.class, Packet21PickupSpawn.ENCODER);
        internalRegisterOutbound(null, 22, Packet22Collect.class, Packet22Collect.ENCODER);
        internalRegisterOutbound(null, 23, Packet23VehicleSpawn.class, Packet23VehicleSpawn.ENCODER);
        internalRegisterOutbound(null, 24, Packet24MobSpawn.class, Packet24MobSpawn.ENCODER);
        internalRegisterOutbound(null, 25, Packet25EntityPainting.class, Packet25EntityPainting.ENCODER);
        internalRegisterOutbound(null, 28, Packet28EntityVelocity.class, Packet28EntityVelocity.ENCODER);
        internalRegisterOutbound(null, 29, Packet29DestroyEntity.class, Packet29DestroyEntity.ENCODER);
        internalRegisterOutbound(null, 30, Packet30Entity.class, Packet30Entity.ENCODER);
        internalRegisterOutbound(null, 31, Packet31RelEntityMove.class, Packet31RelEntityMove.ENCODER);
        internalRegisterOutbound(null, 32, Packet32EntityLook.class, Packet32EntityLook.ENCODER);
        internalRegisterOutbound(null, 33, Packet33RelEntityMoveLook.class, Packet33RelEntityMoveLook.ENCODER);
        internalRegisterOutbound(null, 34, Packet34EntityTeleport.class, Packet34EntityTeleport.ENCODER);
        internalRegisterOutbound(null, 38, Packet38EntityStatus.class, Packet38EntityStatus.ENCODER);
        internalRegisterOutbound(null, 39, Packet39AttachEntity.class, Packet39AttachEntity.ENCODER);
        internalRegisterOutbound(null, 40, Packet40EntityMetadata.class, Packet40EntityMetadata.ENCODER);
        internalRegisterOutbound(null, 50, Packet50PreChunk.class, Packet50PreChunk.ENCODER);
        internalRegisterOutbound(null, 51, Packet51MapChunk.class, Packet51MapChunk.ENCODER);
        internalRegisterOutbound(null, 52, Packet52MultiBlockChange.class, Packet52MultiBlockChange.ENCODER);
        internalRegisterOutbound(null, 53, Packet53BlockChange.class, Packet53BlockChange.ENCODER);
        internalRegisterOutbound(null, 54, Packet54PlayNoteBlock.class, Packet54PlayNoteBlock.ENCODER);
        internalRegisterOutbound(null, 60, Packet60Explosion.class, Packet60Explosion.ENCODER);
        internalRegisterOutbound(null, 61, Packet61.class, Packet61.ENCODER);
        internalRegisterOutbound(null, 70, Packet70Bed.class, Packet70Bed.ENCODER);
        internalRegisterOutbound(null, 71, Packet71Weather.class, Packet71Weather.ENCODER);
        internalRegisterOutbound(null, 100, Packet100OpenWindow.class, Packet100OpenWindow.ENCODER);
        internalRegisterDuplex(null, 101, Packet101CloseWindow.class, Packet101CloseWindow.CODEC);
        internalRegisterInbound(null, 102, Packet102WindowClick.class, Packet102WindowClick.DECODER);
        internalRegisterOutbound(null, 103, Packet103SetSlot.class, Packet103SetSlot.ENCODER);
        internalRegisterOutbound(null, 104, Packet104WindowItems.class, Packet104WindowItems.ENCODER);
        internalRegisterOutbound(null, 105, Packet105CraftProgressBar.class, Packet105CraftProgressBar.ENCODER);
        internalRegisterDuplex(null, 106, Packet106Transaction.class, Packet106Transaction.CODEC);
        internalRegisterDuplex(null, 130, Packet130UpdateSign.class, Packet130UpdateSign.CODEC);
        internalRegisterOutbound(null, 131, Packet131.class, Packet131.ENCODER);
        internalRegisterOutbound(null, 200, Packet200Statistic.class, Packet200Statistic.ENCODER);
        internalRegisterDuplex(null, 250, Packet250PluginMessage.class, Packet250PluginMessage.CODEC);
        internalRegisterDuplex(null, 255, Packet255KickDisconnect.class, Packet255KickDisconnect.CODEC);
    }
}
