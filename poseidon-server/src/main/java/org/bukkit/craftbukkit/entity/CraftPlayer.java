package org.bukkit.craftbukkit.entity;

import com.legacyminecraft.poseidon.network.connection.PlayerConnection;
import net.minecraft.server.ChunkCoordinates;
import net.minecraft.server.EntityHuman;
import net.minecraft.server.EntityPlayer;
import net.minecraft.server.EntityTracker;
import net.minecraft.server.EntityTrackerEntry;
import net.minecraft.server.NBTTagCompound;
import net.minecraft.server.NetServerHandler;
import net.minecraft.server.Packet131;
import net.minecraft.server.Packet200Statistic;
import net.minecraft.server.Packet3Chat;
import net.minecraft.server.Packet51MapChunk;
import net.minecraft.server.Packet53BlockChange;
import net.minecraft.server.Packet54PlayNoteBlock;
import net.minecraft.server.Packet61;
import net.minecraft.server.Packet6SpawnPosition;
import net.minecraft.server.WorldServer;
import org.bukkit.Achievement;
import org.bukkit.Effect;
import org.bukkit.Instrument;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Note;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.map.CraftMapView;
import org.bukkit.craftbukkit.map.RenderData;
import org.bukkit.craftbukkit.profile.CraftPlayerProfile;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.map.MapView;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.StandardMessenger;
import org.bukkit.profile.PlayerProfile;
import org.jspecify.annotations.Nullable;

import java.net.InetSocketAddress;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class CraftPlayer extends CraftHumanEntity implements Player {

    // Poseidon start
    public static final String EXTRA_DATA_KEY = "ExtraData";

    private final Set<UUID> hiddenPlayers = new HashSet<>();
    private long firstPlayed = 0;
    private boolean hasPlayedBefore = false;
    private long lastSaveTime;
    // Poseidon end

    public CraftPlayer(CraftServer server, EntityPlayer entity) {
        super(server, entity);

        this.firstPlayed = System.currentTimeMillis(); // Poseidon - backport OfflinePlayer API
    }

    @Override
    public boolean isOp() {
        return this.server.getHandle().isOp(getName());
    }

    @Override
    public void setOp(boolean value) {
        if (value == isOp()) return;

        if (value) {
            this.server.getHandle().e(getName());
        } else {
            this.server.getHandle().f(getName());
        }

        this.perm.recalculatePermissions();
    }

    public boolean isPlayer() {
        return true;
    }

    public boolean isOnline() {
        for (EntityPlayer player : this.server.getHandle().players) {
            if (player.name.equalsIgnoreCase(getName())) {
                return true;
            }
        }
        return false;
    }

    public InetSocketAddress getAddress() {
        return getHandle().netServerHandler.networkManager.getSocketAddress();
    }

    @Override
    public EntityPlayer getHandle() {
        return (EntityPlayer) this.entity;
    }

    // Poseidon start
    public Player getPlayer() {
        return this;
    }

    public PlayerProfile getPlayerProfile() {
        return new CraftPlayerProfile(this.getHandle().profile);
    }
    // Poseidon end

    public double getEyeHeight() {
        return getEyeHeight(false);
    }

    public double getEyeHeight(boolean ignoreSneaking) {
        if (ignoreSneaking) {
            return 1.62D;
        } else {
            if (isSneaking()) {
                return 1.54D; // Poseidon - 1.42 -> 1.54
            } else {
                return 1.62D;
            }
        }
    }

    public void setHandle(final EntityPlayer entity) {
        super.setHandle(entity);
        this.entity = entity;
    }

    public void sendRawMessage(String message) {
        getHandle().netServerHandler.sendPacket(new Packet3Chat(message));
    }

    public void sendMessage(String message) {
        this.sendRawMessage(message);
    }

    // Poseidon start
    @Override
    public void sendMessage(String[] messages) {
        getHandle().netServerHandler.sendMessages(messages);
    }
    // Poseidon end

    // Poseidon start - implement plugin messaging
    public void sendPluginMessage(Plugin source, String channel, byte[] message) {
        StandardMessenger.validatePluginMessage(this.server.getMessenger(), source, channel, message);

        PlayerConnection connection = getConnection();
        if (connection != null) {
            connection.sendPluginMessage(source, channel, message);
        }
    }

    public Set<String> getListeningPluginChannels() {
        PlayerConnection connection = getConnection();
        return connection == null ? Set.of() : connection.getListeningPluginChannels();
    }
    // Poseidon end

    public String getDisplayName() {
        return getHandle().displayName;
    }

    public void setDisplayName(final String name) {
        getHandle().displayName = name;
    }

    // Poseidon start - authentication API
    public boolean isAuthenticated() {
        return getHandle().netServerHandler.getConnection().isAuthenticated();
    }
    // Poseidon end

    // Poseidon start - implement name tag API
    public String getNameTag() {
        return getHandle().nameTag;
    }

    public void setNameTag(String tag) {
        getHandle().nameTag = tag.length() <= 16 ? tag : tag.substring(0, 16);
        EntityTracker tracker = ((WorldServer) getHandle().world).tracker;
        tracker.untrackEntityImmediately(getHandle());
        this.server.getServer().queueSyncTask(() -> tracker.track(getHandle()));
    }
    // Poseidon end

    @Override
    public String toString() {
        return "CraftPlayer{" + "name=" + getName() + '}';
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final CraftPlayer other = (CraftPlayer) obj;
        return (this.getName() == null) ? (other.getName() == null) : this.getName().equals(other.getName());
    }

    @Override
    public int hashCode() {
        int hash = 5;
        hash = 97 * hash + (this.getName() != null ? this.getName().hashCode() : 0);
        return hash;
    }

    public void kickPlayer(@Nullable String message) {
        if (isOnline() && !getHandle().netServerHandler.disconnected.get()) { // Poseidon - fix disconnect spam
            getHandle().netServerHandler.disconnect(message == null ? "" : message);
        }
    }

    // Poseidon start
    public void clearPermissions() {
        this.perm.clearPermissions();
    }
    // Poseidon end

    public void setCompassTarget(Location loc) {
        // Do not directly assign here, from the packethandler we'll assign it.
        getHandle().netServerHandler.sendPacket(new Packet6SpawnPosition(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
    }

    public Location getCompassTarget() {
        return getHandle().compassTarget;
    }

    public void chat(String msg) {
        getHandle().netServerHandler.chat(msg);
    }

    public boolean performCommand(String command) {
        return this.server.dispatchCommand(this, command);
    }

    public void playNote(Location loc, byte instrument, byte note) {
        getHandle().netServerHandler.sendPacket(new Packet54PlayNoteBlock(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), instrument, note));
    }

    public void playNote(Location loc, Instrument instrument, Note note) {
        getHandle().netServerHandler.sendPacket(new Packet54PlayNoteBlock(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), instrument.getType(), note.getId()));
    }

    public void playEffect(Location loc, Effect effect, int data) {
        int packetData = effect.getId();
        Packet61 packet = new Packet61(packetData, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), data);
        getHandle().netServerHandler.sendPacket(packet);
    }

    public void sendBlockChange(Location loc, Material material, byte data) {
        sendBlockChange(loc, material.getId(), data);
    }

    public void sendBlockChange(Location loc, int material, byte data) {
        Packet53BlockChange packet = new Packet53BlockChange(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), ((CraftWorld) loc.getWorld()).getHandle());

        packet.material = material;
        packet.data = data;
        getHandle().netServerHandler.sendPacket(packet);
    }

    public boolean sendChunkChange(Location loc, int sx, int sy, int sz, byte[] data) {
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();

        int cx = x >> 4;
        int cz = z >> 4;

        if (sx <= 0 || sy <= 0 || sz <= 0) {
            return false;
        }

        if ((x + sx - 1) >> 4 != cx || (z + sz - 1) >> 4 != cz || y < 0 || y + sy > 128) {
            return false;
        }

        if (data.length != (sx * sy * sz * 5) / 2) {
            return false;
        }

        Packet51MapChunk packet = new Packet51MapChunk(x, y, z, sx, sy, sz, data);

        getHandle().netServerHandler.sendPacket(packet);

        return true;
    }

    public void sendMap(MapView map) {
        RenderData data = ((CraftMapView) map).render(this);
        for (int x = 0; x < 128; ++x) {
            byte[] bytes = new byte[131];
            bytes[1] = (byte) x;
            for (int y = 0; y < 128; ++y) {
                bytes[y + 3] = data.buffer[y * 128 + x];
            }
            Packet131 packet = new Packet131((short) Material.MAP.getId(), map.getId(), bytes);
            getHandle().netServerHandler.sendPacket(packet);
        }
    }

    @Override
    public boolean teleport(Location location) {
        // Grab the EntityPlayer
        EntityPlayer entity = getHandle();
        // From = Players current Location
        Location from = this.getLocation();
        // To = Players new Location if Teleport is Successful
        Location to = location;
        // Create & Call the Teleport Event.
        PlayerTeleportEvent event = new PlayerTeleportEvent(this, from, to);
        this.server.getPluginManager().callEvent(event);
        // Return False to inform the Plugin that the Teleport was unsuccessful/cancelled.
        if (event.isCancelled()) {
            return false;
        }
        // Poseidon start - leave bed or vehicle before teleporting
        if (isSleeping()) {
            wakeup(false);
        }
        entity.mount(null);
        // Poseidon end
        // Update the From Location
        from = event.getFrom();
        // Grab the new To Location dependent on whether the event was cancelled.
        to = event.getTo();
        // Grab the To and From World Handles.
        WorldServer fromWorld = ((CraftWorld) from.getWorld()).getHandle();
        WorldServer toWorld = ((CraftWorld) to.getWorld()).getHandle();

        // Check if the fromWorld and toWorld are the same.
        if (fromWorld == toWorld) {
            entity.netServerHandler.teleport(to);
        } else {
            this.server.getHandle().moveToWorld(entity, toWorld.dimension, to);
        }
        return true;
    }

    // Poseidon start - backport async chunk API
    @Override
    protected boolean canTeleport() {
        return isOnline();
    }
    // Poseidon end

    public void setSneaking(boolean sneak) {
        getHandle().setSneak(sneak);
    }

    public boolean isSneaking() {
        return getHandle().isSneaking();
    }

    public void loadData() {
        this.server.getHandle().playerFileData.b(getHandle());
    }

    public void saveData() {
        this.server.getHandle().playerFileData.a(getHandle());
    }

    public void updateInventory() {
        getHandle().updateInventory(getHandle().activeContainer);
    }

    public void setSleepingIgnored(boolean isSleeping) {
        getHandle().fauxSleeping = isSleeping;
        ((CraftWorld) getWorld()).getHandle().checkSleepStatus();
    }

    public boolean isSleepingIgnored() {
        return getHandle().fauxSleeping;
    }

    public void awardAchievement(Achievement achievement) {
        sendStatistic(achievement.getId(), 1);
    }

    public void incrementStatistic(Statistic statistic) {
        incrementStatistic(statistic, 1);
    }

    public void incrementStatistic(Statistic statistic, int amount) {
        sendStatistic(statistic.getId(), amount);
    }

    public void incrementStatistic(Statistic statistic, Material material) {
        incrementStatistic(statistic, material, 1);
    }

    public void incrementStatistic(Statistic statistic, Material material, int amount) {
        if (!statistic.isSubstatistic()) {
            throw new IllegalArgumentException("Given statistic is not a substatistic");
        }
        if (statistic.isBlock() != material.isBlock()) {
            throw new IllegalArgumentException("Given material is not valid for this substatistic");
        }

        int mat = material.getId();

        if (!material.isBlock()) {
            mat -= 255;
        }

        sendStatistic(statistic.getId() + mat, amount);
    }

    private void sendStatistic(int id, int amount) {
        while (amount > Byte.MAX_VALUE) {
            sendStatistic(id, Byte.MAX_VALUE);
            amount -= Byte.MAX_VALUE;
        }

        getHandle().netServerHandler.sendPacket(new Packet200Statistic(id, amount));
    }

    public void setPlayerTime(long time, boolean relative) {
        getHandle().timeOffset = time;
        getHandle().relativeTime = relative;
    }

    public long getPlayerTimeOffset() {
        return getHandle().timeOffset;
    }

    public long getPlayerTime() {
        return getHandle().getPlayerTime();
    }

    public boolean isPlayerTimeRelative() {
        return getHandle().relativeTime;
    }

    public void resetPlayerTime() {
        setPlayerTime(0, true);
    }

    public boolean isBanned() {
        return this.server.getHandle().banByName.contains(getName().toLowerCase());
    }

    public void setBanned(boolean value) {
        if (value) {
            this.server.getHandle().a(getName().toLowerCase());
        } else {
            this.server.getHandle().b(getName().toLowerCase());
        }
    }

    public boolean isWhitelisted() {
        return this.server.getHandle().e().contains(getName().toLowerCase());
    }

    public void setWhitelisted(boolean value) {
        if (value) {
            this.server.getHandle().k(getName().toLowerCase());
        } else {
            this.server.getHandle().l(getName().toLowerCase());
        }
    }

    // Poseidon start - backport vanish API
    public void hidePlayer(Player player) {
        if (!this.equals(player) && this.hiddenPlayers.add(player.getUniqueId())) {
            EntityTracker tracker = ((WorldServer) this.entity.world).tracker;
            EntityPlayer other = ((CraftPlayer) player).getHandle();
            EntityTrackerEntry entry = tracker.entries.get(other.id);

            if (entry != null) {
                entry.c(getHandle());
            }
        }
    }

    public void showPlayer(Player player) {
        if (!this.equals(player) && this.hiddenPlayers.remove(player.getUniqueId())) {
            EntityTracker tracker = ((WorldServer) this.entity.world).tracker;
            EntityPlayer other = ((CraftPlayer) player).getHandle();
            EntityTrackerEntry entry = tracker.entries.get(other.id);

            if (entry != null && !entry.trackedPlayers.contains(getHandle())) {
                entry.b(getHandle());
            }
        }
    }

    public boolean canSee(Player player) {
        return !this.hiddenPlayers.contains(player.getUniqueId());
    }

    public void removeDisconnectingPlayer(Player player) {
        this.hiddenPlayers.remove(player.getUniqueId());
    }
    // Poseidon end

    // Poseidon start - network API
    public @Nullable PlayerConnection getConnection() {
        NetServerHandler netServerHandler = getHandle().netServerHandler;
        return netServerHandler == null ? null : netServerHandler.networkManager;
    }

    public int getPing() {
        PlayerConnection connection = getConnection();
        return connection == null ? 0 : connection.getPing();
    }
    // Poseidon end

    // Poseidon start - backport OfflinePlayer API
    public boolean isConnected() {
        NetServerHandler netServerHandler = getHandle().netServerHandler;
        return netServerHandler != null && !netServerHandler.disconnected.get();
    }

    public long getFirstPlayed() {
        return this.firstPlayed;
    }

    public boolean hasPlayedBefore() {
        return this.hasPlayedBefore;
    }

    public long getLastLogin() {
        return getHandle().loginTime;
    }

    public long getLastSeen() {
        return isOnline() ? System.currentTimeMillis() : this.lastSaveTime;
    }

    public @Nullable Location getRespawnLocation(boolean loadLocationAndValidate) {
        EntityPlayer handle = getHandle();
        return resolveRespawnLocation(this.server, handle.getBed(), handle.spawnWorld, loadLocationAndValidate);
    }

    public static @Nullable Location resolveRespawnLocation(CraftServer server, @Nullable ChunkCoordinates bed,
            String spawnWorld, boolean loadLocationAndValidate) {
        if (bed == null) {
            return null;
        }

        World world = spawnWorld.isEmpty() ? server.getWorlds().get(0) : server.getWorld(spawnWorld);
        if (world == null) {
            return null;
        }

        if (!loadLocationAndValidate) {
            return new Location(world, bed.x, bed.y, bed.z);
        }

        ChunkCoordinates spawn = EntityHuman.getBed(((CraftWorld) world).getHandle(), bed);
        if (spawn == null) {
            return null;
        }

        return new Location(world, spawn.x + 0.5, spawn.y, spawn.z + 0.5);
    }

    public static @Nullable String getLastKnownName(NBTTagCompound nbttagcompound) {
        NBTTagCompound data = nbttagcompound.k(EXTRA_DATA_KEY);
        String lastKnownName = data.hasKey("LastKnownName")
                ? data.getString("LastKnownName")
                : nbttagcompound.getString("lastKnownName"); // legacy location
        return lastKnownName.isBlank() ? null : lastKnownName;
    }

    public void readExtraData(NBTTagCompound nbttagcompound) {
        this.hasPlayedBefore = true;
        if (nbttagcompound.hasKey(EXTRA_DATA_KEY)) {
            NBTTagCompound data = nbttagcompound.k(EXTRA_DATA_KEY);
            this.firstPlayed = data.getLong("FirstPlayed");
        }
    }

    public void setExtraData(NBTTagCompound nbttagcompound) {
        this.lastSaveTime = System.currentTimeMillis();

        NBTTagCompound data = new NBTTagCompound();
        data.setString("LastKnownName", getHandle().name);
        data.setLong("FirstPlayed", getFirstPlayed());
        data.setLong("LastLogin", getHandle().loginTime);
        data.setLong("LastSeen", this.lastSaveTime);
        nbttagcompound.a(EXTRA_DATA_KEY, data);
    }
    // Poseidon end
}
