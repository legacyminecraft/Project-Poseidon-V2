package org.bukkit.craftbukkit;

import com.legacyminecraft.poseidon.profile.MinecraftProfile;
import net.minecraft.server.ChunkCoordinates;
import net.minecraft.server.InventoryPlayer;
import net.minecraft.server.NBTTagCompound;
import net.minecraft.server.NBTTagDouble;
import net.minecraft.server.NBTTagFloat;
import net.minecraft.server.NBTTagList;
import net.minecraft.server.PlayerNBTManager;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftInventoryPlayer;
import org.bukkit.craftbukkit.persistence.CraftPersistentDataContainer;
import org.bukkit.craftbukkit.profile.CraftPlayerProfile;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.profile.PlayerProfile;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.function.Function;

public class CraftOfflinePlayer implements OfflinePlayer {

    private final MinecraftProfile profile; // Poseidon - replace name with profile
    private final CraftServer server;

    // Poseidon start
    private final PlayerNBTManager storage;
    private @Nullable NBTTagCompound currentData;
    private @Nullable PlayerInventory currentInventory;
    // Poseidon end

    // Poseidon - change signature
    protected CraftOfflinePlayer(CraftServer server, MinecraftProfile profile) {
        this.server = server;
        this.profile = profile;
        this.storage = (PlayerNBTManager) server.getServer().worlds.get(0).p(); // Poseidon
    }

    public boolean isOnline() {
        return getPlayer() != null; // Poseidon
    }

    // Poseidon start - backport OfflinePlayer API
    public boolean isConnected() {
        return false;
    }
    // Poseidon end

    // Poseidon start
    public @Nullable String getName() {
        Player player = getPlayer();
        if (player != null) {
            return player.getName();
        }

        MinecraftProfile profile = this.profile;
        if (profile.name() != null && !profile.name().isBlank()) {
            return profile.name();
        }

        NBTTagCompound data = getData();
        return data == null ? null : CraftPlayer.getLastKnownName(data);
    }

    public UUID getUniqueId() {
        return this.profile.id();
    }

    public PlayerProfile getPlayerProfile() {
        return new CraftPlayerProfile(this.profile);
    }

    public @Nullable Player getPlayer() {
        return this.server.getPlayer(getUniqueId());
    }
    // Poseidon end

    public Server getServer() {
        return this.server;
    }

    public boolean isOp() {
        return this.server.getHandle().isOp(getName().toLowerCase());
    }

    public void setOp(boolean value) {
        if (value == isOp()) return;

        if (value) {
            this.server.getHandle().e(getName().toLowerCase());
        } else {
            this.server.getHandle().f(getName().toLowerCase());
        }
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

    // Poseidon start
    public @Nullable NBTTagCompound getData() {
        return this.storage.a(this.profile);
    }

    private void saveData(NBTTagCompound compound) {
        this.storage.saveData(this.profile.name(), this.profile.id(), compound);
    }

    private <T extends @Nullable Object> T useData(Function<NBTTagCompound, T> function) {
        // nested use shares the same data, the outermost call saves it
        if (this.currentData != null) {
            return function.apply(this.currentData);
        }

        NBTTagCompound data = getData();
        // data without a position doesn't come from a player that has joined, and would fail to load on login
        if (data == null || !data.hasKey("Pos")) {
            throw new IllegalStateException("No player data exists for " + getUniqueId()
                    + ", the player has never joined the server");
        }

        this.currentData = data;
        try {
            T result = function.apply(data);
            saveData(data);
            return result;
        } finally {
            this.currentData = null;
        }
    }
    // Poseidon end

    // Poseidon start - PersistentDataContainer API
    @Override
    public PersistentDataContainer getPersistentDataContainer() {
        throw new UnsupportedOperationException("Cannot call getPersistentDataContainer() on OfflinePlayer." +
                " Use usePersistentDataContainer() instead.");
    }

    @Override
    public <T extends @Nullable Object> T usePersistentDataContainer(Function<PersistentDataContainer, T> function) {
        Player player = getPlayer();
        if (player != null) {
            return player.usePersistentDataContainer(function);
        }

        return useData(data -> {
            NBTTagCompound compound = data.k(CraftPersistentDataContainer.TAG_KEY);
            if (!data.hasKey(CraftPersistentDataContainer.TAG_KEY)) {
                data.a(CraftPersistentDataContainer.TAG_KEY, compound);
            }

            return function.apply(new CraftPersistentDataContainer(compound));
        });
    }
    // Poseidon end

    // Poseidon start - offline inventory API
    @Override
    public <T extends @Nullable Object> T useInventory(Function<PlayerInventory, T> function) {
        Player player = getPlayer();
        if (player != null) {
            return player.useInventory(function);
        }

        // nested use shares the same inventory, the outermost call writes it back
        if (this.currentInventory != null) {
            return function.apply(this.currentInventory);
        }

        return useData(data -> {
            InventoryPlayer inventory = new InventoryPlayer(null);
            inventory.b(data.l("Inventory"));
            this.currentInventory = new CraftInventoryPlayer(inventory);

            try {
                T result = function.apply(this.currentInventory);
                data.a("Inventory", inventory.a(new NBTTagList()));
                return result;
            } finally {
                this.currentInventory = null;
            }
        });
    }
    // Poseidon end

    // Poseidon start - backport OfflinePlayer API
    private @Nullable NBTTagCompound getExtraData() {
        NBTTagCompound data = getData();
        return data == null ? null : data.k(CraftPlayer.EXTRA_DATA_KEY);
    }

    private long getDataFileLastModified() {
        try {
            File file = this.storage.getPlayerDataFile(this.profile);
            return file.lastModified();
        } catch (IOException e) {
            return 0;
        }
    }

    public long getFirstPlayed() {
        Player player = getPlayer();
        if (player != null) {
            return player.getFirstPlayed();
        }

        NBTTagCompound data = getExtraData();
        if (data == null) {
            return 0;
        }

        return data.hasKey("FirstPlayed") ? data.getLong("FirstPlayed") : getDataFileLastModified();
    }

    public boolean hasPlayedBefore() {
        Player player = getPlayer();
        if (player != null) {
            return player.hasPlayedBefore();
        }

        return getData() != null;
    }

    public long getLastLogin() {
        Player player = getPlayer();
        if (player != null) {
            return player.getLastLogin();
        }

        NBTTagCompound data = getExtraData();
        if (data == null) {
            return 0;
        }

        // if the player file cannot provide accurate data, this is probably the closest we can approximate
        return data.hasKey("LastLogin") ? data.getLong("LastLogin") : getDataFileLastModified();
    }

    public long getLastSeen() {
        Player player = getPlayer();
        if (player != null) {
            return player.getLastSeen();
        }

        NBTTagCompound data = getExtraData();
        if (data == null) {
            return 0;
        }

        // if the player file cannot provide accurate data, this is probably the closest we can approximate
        return data.hasKey("LastSeen") ? data.getLong("LastSeen") : getDataFileLastModified();
    }

    public @Nullable Location getRespawnLocation(boolean loadLocationAndValidate) {
        Player player = getPlayer();
        if (player != null) {
            return player.getRespawnLocation(loadLocationAndValidate);
        }

        NBTTagCompound data = getData();
        if (data == null || !data.hasKey("SpawnX") || !data.hasKey("SpawnY") || !data.hasKey("SpawnZ")) {
            return null;
        }

        ChunkCoordinates bed = new ChunkCoordinates(data.e("SpawnX"), data.e("SpawnY"), data.e("SpawnZ"));
        return CraftPlayer.resolveRespawnLocation(this.server, bed, data.getString("SpawnWorld"), loadLocationAndValidate);
    }

    public @Nullable Location getLocation() {
        Player player = getPlayer();
        if (player != null) {
            return player.getLocation();
        }

        NBTTagCompound data = getData();
        if (data == null) {
            return null;
        }

        NBTTagList pos = data.l("Pos");
        NBTTagList rotation = data.l("Rotation");
        if (pos.c() != 3 || rotation.c() != 2) {
            return null;
        }

        World world = null;
        if (data.hasKey("WorldUUIDMost") && data.hasKey("WorldUUIDLeast")) {
            world = this.server.getWorld(new UUID(data.getLong("WorldUUIDMost"), data.getLong("WorldUUIDLeast")));
        } else if (data.hasKey("World")) {
            world = this.server.getWorld(data.getString("World"));
        }

        if (world == null) {
            world = this.server.getServer().getWorldServer(data.e("Dimension")).getWorld();
        }

        return new Location(
                world,
                ((NBTTagDouble) pos.a(0)).a,
                ((NBTTagDouble) pos.a(1)).a,
                ((NBTTagDouble) pos.a(2)).a,
                ((NBTTagFloat) rotation.a(0)).a,
                ((NBTTagFloat) rotation.a(1)).a);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (!(obj instanceof CraftOfflinePlayer other)) {
            return false;
        }

        return getUniqueId().equals(other.getUniqueId());
    }

    @Override
    public int hashCode() {
        int hash = 5;

        hash = 97 * hash + getUniqueId().hashCode();
        return hash;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[UUID=" + getUniqueId() + "]";
    }
    // Poseidon end
}
