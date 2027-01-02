package org.bukkit.craftbukkit;

import com.google.common.base.Preconditions;
import com.legacyminecraft.poseidon.util.ChunkPos;
import com.legacyminecraft.poseidon.world.chunk.ChunkPriority;
import net.minecraft.server.BiomeBase;
import net.minecraft.server.ChunkCoordinates;
import net.minecraft.server.EntityArrow;
import net.minecraft.server.EntityBoat;
import net.minecraft.server.EntityChicken;
import net.minecraft.server.EntityCow;
import net.minecraft.server.EntityCreeper;
import net.minecraft.server.EntityEgg;
import net.minecraft.server.EntityFallingSand;
import net.minecraft.server.EntityFireball;
import net.minecraft.server.EntityFish;
import net.minecraft.server.EntityGhast;
import net.minecraft.server.EntityItem;
import net.minecraft.server.EntityLiving;
import net.minecraft.server.EntityMinecart;
import net.minecraft.server.EntityPig;
import net.minecraft.server.EntityPigZombie;
import net.minecraft.server.EntitySheep;
import net.minecraft.server.EntitySkeleton;
import net.minecraft.server.EntitySlime;
import net.minecraft.server.EntitySnowball;
import net.minecraft.server.EntitySpider;
import net.minecraft.server.EntitySquid;
import net.minecraft.server.EntityTNTPrimed;
import net.minecraft.server.EntityTypes;
import net.minecraft.server.EntityWeatherStorm;
import net.minecraft.server.EntityWolf;
import net.minecraft.server.EntityZombie;
import net.minecraft.server.Packet4UpdateTime;
import net.minecraft.server.Packet61;
import net.minecraft.server.TileEntity;
import net.minecraft.server.WorldGenBigTree;
import net.minecraft.server.WorldGenForest;
import net.minecraft.server.WorldGenTaiga1;
import net.minecraft.server.WorldGenTaiga2;
import net.minecraft.server.WorldGenTrees;
import net.minecraft.server.WorldProvider;
import net.minecraft.server.WorldServer;
import org.bukkit.BlockChangeDelegate;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.entity.CraftItem;
import org.bukkit.craftbukkit.entity.CraftLightningStrike;
import org.bukkit.craftbukkit.entity.CraftMinecart;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.CreatureType;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Egg;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingSand;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Fish;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.LightningStrike;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Pig;
import org.bukkit.entity.PigZombie;
import org.bukkit.entity.Player;
import org.bukkit.entity.PoweredMinecart;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Spider;
import org.bukkit.entity.Squid;
import org.bukkit.entity.StorageMinecart;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Weather;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.SpawnChangeEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.StandardMessenger;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class CraftWorld implements World {
    private final WorldServer world;
    private Environment environment;
    private final CraftServer server = (CraftServer)Bukkit.getServer();
    //private ConcurrentMap<Integer, CraftChunk> unloadedChunks = new MapMaker().weakValues().makeMap(); // Poseidon
    private final @Nullable ChunkGenerator generator;
    private final List<BlockPopulator> populators = new ArrayList<>();

    private static final Random rand = new Random();

    public CraftWorld(WorldServer world, @Nullable ChunkGenerator gen, Environment env) {
        this.world = world;
        this.generator = gen;

        this.environment = env;
    }

    // Poseidon start - remove chunk cache
    /*public void preserveChunk(CraftChunk chunk) {
        chunk.breakLink();
        unloadedChunks.put((chunk.getX() << 16) + chunk.getZ(), chunk);
    }

    public Chunk popPreservedChunk(int x, int z) {
        return unloadedChunks.remove((x << 16) + z);
    }*/
    // Poseidon end

    public Block getBlockAt(int x, int y, int z) {
        return getChunkAt(x >> 4, z >> 4).getBlock(x & 0xF, y, z & 0xF); // Poseidon - don't apply mask to y coordinate
    }

    public int getBlockTypeIdAt(int x, int y, int z) {
        return this.world.getTypeId(x, y, z);
    }

    public int getHighestBlockYAt(int x, int z) {
        return this.world.getHighestBlockYAt(x, z);
    }

    public Location getSpawnLocation() {
        ChunkCoordinates spawn = this.world.getSpawn();
        return new Location(this, spawn.x, spawn.y, spawn.z, this.world.worldData.getSpawnYaw(), this.world.worldData.getSpawnPitch()); // Poseidon - add yaw and pitch
    }

    // Poseidon start - backport setSpawnLocation overloads
    public boolean setSpawnLocation(Location location) {
        Preconditions.checkArgument(location != null, "location cannot be null");
        return equals(location.getWorld()) && setSpawnLocation(location.getBlockX(), location.getBlockY(), location.getBlockZ(), location.getYaw(), location.getPitch());
    }

    public boolean setSpawnLocation(int x, int y, int z, float yaw) {
        return setSpawnLocation(x, y, z, yaw, 0.0F);
    }

    private boolean setSpawnLocation(int x, int y, int z, float yaw, float pitch) {
        // Poseidon end
        try {
            Location previousLocation = getSpawnLocation();
            this.world.worldData.setSpawn(x, y, z, yaw, pitch); // Poseidon - add yaw and pitch

            // Notify anyone who's listening.
            SpawnChangeEvent event = new SpawnChangeEvent(this, previousLocation);
            this.server.getPluginManager().callEvent(event);

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public Chunk getChunkAt(int x, int z) {
        return this.world.chunkProviderServer.getChunkAt(x, z).bukkitChunk;
    }

    // Poseidon start - backport async chunk API
    @Override
    public @Nullable Chunk getChunkAt(int x, int z, boolean generate) {
        net.minecraft.server.Chunk chunk = this.world.chunkProviderServer.getChunkAt(x, z, generate);
        return chunk != null ? chunk.bukkitChunk : null;
    }

    @Override
    public boolean isChunkGenerated(int x, int z) {
        return CompletableFuture.supplyAsync(() -> this.world.chunkProviderServer.isChunkGenerated(x, z), this::runOnMainThread).join();
    }

    @Override
    public void getChunkAtAsync(int x, int z, boolean gen, boolean urgent, Consumer<? super @Nullable Chunk> cb) {
        Preconditions.checkArgument(cb != null, "cb cannot be null");

        runOnMainThread(() -> this.world.chunkProviderServer.requestChunk(x, z, gen, urgent ? ChunkPriority.HIGH : ChunkPriority.NORMAL, cb));
    }

    @Override
    public void getChunksAtAsync(int minX, int minZ, int maxX, int maxZ, boolean urgent, Runnable cb) {
        Preconditions.checkArgument(cb != null, "cb cannot be null");
        Preconditions.checkArgument(minX <= maxX, "minX cannot be greater than maxX");
        Preconditions.checkArgument(minZ <= maxZ, "minZ cannot be greater than maxZ");

        runOnMainThread(() -> {
            // All callbacks are executed on the main thread
            long[] remaining = {((long) maxX - minX + 1) * ((long) maxZ - minZ + 1)};
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    getChunkAtAsync(x, z, true, urgent, _ -> {
                        if (--remaining[0] == 0) {
                            cb.run();
                        }
                    });
                }
            }
        });
    }

    private void runOnMainThread(Runnable task) {
        if (this.server.isPrimaryThread()) {
            task.run();
        } else {
            this.server.getServer().queueSyncTask(task);
            this.server.getServer().wakeUpPrimaryThread();
        }
    }

    @Override
    public boolean addPluginChunkTicket(int x, int z, Plugin plugin) {
        Preconditions.checkArgument(plugin != null, "plugin cannot be null");
        Preconditions.checkState(plugin.isEnabled(), "plugin is not enabled");

        if (this.world.chunkProviderServer.getTickets().add(ChunkPos.of(x, z), plugin)) {
            getChunkAt(x, z); // Ensure that the chunk is loaded
            return true;
        }
        return false;
    }

    @Override
    public boolean removePluginChunkTicket(int x, int z, Plugin plugin) {
        Preconditions.checkArgument(plugin != null, "plugin cannot be null");

        if (this.world.chunkProviderServer.getTickets().remove(ChunkPos.of(x, z), plugin)) {
            if (!this.world.chunkProviderServer.getTickets().hasTickets(ChunkPos.of(x, z)) && !this.world.manager.isChunkWatched(x, z)) {
                this.world.chunkProviderServer.queueUnload(x, z);
            }
            return true;
        }
        return false;
    }

    @Override
    public void removePluginChunkTickets(Plugin plugin) {
        Preconditions.checkArgument(plugin != null, "plugin cannot be null");

        this.world.chunkProviderServer.getTickets().getChunks(plugin)
                .forEach(chunkPos -> removePluginChunkTicket(ChunkPos.x(chunkPos), ChunkPos.z(chunkPos), plugin));
    }

    @Override
    public Collection<Plugin> getPluginChunkTickets(int x, int z) {
        return this.world.chunkProviderServer.getTickets().getPlugins(ChunkPos.of(x, z));
    }

    @Override
    public Map<Plugin, Collection<Chunk>> getPluginChunkTickets() {
        Map<Plugin, Collection<Chunk>> result = new HashMap<>();
        this.world.chunkProviderServer.getTickets().getAll().forEach((plugin, chunkPositions) -> {
            List<Chunk> chunks = new ArrayList<>(chunkPositions.size());
            chunkPositions.forEach(chunkPos -> chunks.add(getChunkAt(ChunkPos.x(chunkPos), ChunkPos.z(chunkPos))));
            result.put(plugin, Collections.unmodifiableList(chunks));
        });
        return Collections.unmodifiableMap(result);
    }
    // Poseidon end

    public Chunk getChunkAt(Block block) {
        return getChunkAt(block.getX() >> 4, block.getZ() >> 4);
    }

    public boolean isChunkLoaded(int x, int z) {
        return this.world.chunkProviderServer.isChunkLoaded(x, z);
    }

    public Chunk[] getLoadedChunks() {
        Object[] chunks = this.world.chunkProviderServer.chunks.values().toArray();
        org.bukkit.Chunk[] craftChunks = new CraftChunk[chunks.length];

        for (int i = 0; i < chunks.length; i++) {
            net.minecraft.server.Chunk chunk = (net.minecraft.server.Chunk) chunks[i];
            craftChunks[i] = chunk.bukkitChunk;
        }

        return craftChunks;
    }

    public void loadChunk(int x, int z) {
        loadChunk(x, z, true);
    }

    public boolean unloadChunk(Chunk chunk) {
        return unloadChunk(chunk.getX(), chunk.getZ());
    }

    public boolean unloadChunk(int x, int z) {
        return unloadChunk(x, z, true);
    }

    public boolean unloadChunk(int x, int z, boolean save) {
        return unloadChunk(x, z, save, false);
    }

    public boolean unloadChunkRequest(int x, int z) {
        return unloadChunkRequest(x, z, true);
    }

    public boolean unloadChunkRequest(int x, int z, boolean safe) {
        if (safe && isChunkInUse(x, z)) {
            return false;
        }

        this.world.chunkProviderServer.queueUnload(x, z);

        return true;
    }

    public boolean unloadChunk(int x, int z, boolean save, boolean safe) {
        if (safe && isChunkInUse(x, z)) {
            return false;
        }

        // Poseidon start - backport async chunk API
        if (this.world.chunkProviderServer.getTickets().hasTickets(ChunkPos.of(x, z))) {
            return false;
        }
        return unloadChunk0(x, z, save);
    }

    private boolean unloadChunk0(int x, int z, boolean save) {
        // Poseidon end
        net.minecraft.server.Chunk chunk = this.world.chunkProviderServer.getOrCreateChunk(x, z);

        if (save && !chunk.isEmpty()) {
            chunk.removeEntities();
            this.world.chunkProviderServer.saveChunk(chunk);
            this.world.chunkProviderServer.saveChunkNOP(chunk);
        }

        // Poseidon start
        //preserveChunk((CraftChunk) chunk.bukkitChunk);
        this.world.chunkProviderServer.unloadQueue.remove(ChunkPos.of(x, z));
        this.world.chunkProviderServer.removeChunk(x, z);
        //world.chunkProviderServer.chunkList.remove(chunk);
        // Poseidon end

        return true;
    }

    public boolean regenerateChunk(int x, int z) {
        unloadChunk0(x, z, false); // Poseidon - backport async chunk API

        this.world.chunkProviderServer.unloadQueue.remove(ChunkPos.of(x, z)); // Poseidon

        net.minecraft.server.Chunk chunk = null;

        if (this.world.chunkProviderServer.chunkProvider == null) {
            chunk = this.world.chunkProviderServer.emptyChunk;
        } else {
            chunk = this.world.chunkProviderServer.chunkProvider.getOrCreateChunk(x, z);
        }

        chunkLoadPostProcess(chunk, x, z);

        refreshChunk(x, z);

        return chunk != null;
    }

    public boolean refreshChunk(int x, int z) {
        if (!isChunkLoaded(x, z)) {
            return false;
        }

        int px = x << 4;
        int pz = z << 4;

        // If there are more than 10 updates to a chunk at once, it carries out the update as a cuboid
        // This flags 16 blocks in a line along the bottom for update and then flags a block at the opposite corner at the top
        // The cuboid that contains these 17 blocks covers the entire chunk
        // The server will compress the chunk and send it to all clients

        for (int xx = px; xx < (px + 16); xx++) {
            this.world.notify(xx, 0, pz);
        }
        this.world.notify(px, 127, pz + 15);

        return true;
    }


    public boolean isChunkInUse(int x, int z) {
        Player[] players = this.server.getOnlinePlayers();

        for (Player player : players) {
            Location loc = player.getLocation();
            if (loc.getWorld() != this.world.chunkProviderServer.world.getWorld()) {
                continue;
            }

            // If the chunk is within 256 blocks of a player, refuse to accept the unload request
            // This is larger than the distance of loaded chunks that actually surround a player
            // The player is the center of a 21x21 chunk grid, so the edge is 10 chunks (160 blocks) away from the player
            if (Math.abs(loc.getBlockX() - (x << 4)) <= 256 && Math.abs(loc.getBlockZ() - (z << 4)) <= 256) {
                return true;
            }
        }
        return false;
    }

    public boolean loadChunk(int x, int z, boolean generate) {
        if (generate) {
            // Use the default variant of loadChunk when generate == true.
            return this.world.chunkProviderServer.getChunkAt(x, z) != null;
        }

        return this.world.chunkProviderServer.getChunkAt(x, z, false) != null; // Poseidon - async chunk system
    }

    private void chunkLoadPostProcess(net.minecraft.server.@Nullable Chunk chunk, int x, int z) {
        if (chunk != null) {
            // Poseidon start - async chunk system
            this.world.chunkProviderServer.addChunk(chunk, x, z);
            this.world.chunkProviderServer.populateChunksAround(chunk, x, z);
            // Poseidon end
        }
    }

    public boolean isChunkLoaded(Chunk chunk) {
        return isChunkLoaded(chunk.getX(), chunk.getZ());
    }

    public void loadChunk(Chunk chunk) {
        loadChunk(chunk.getX(), chunk.getZ());
        ((CraftChunk) getChunkAt(chunk.getX(), chunk.getZ())).getHandle().bukkitChunk = chunk;
    }

    public WorldServer getHandle() {
        return this.world;
    }

    public org.bukkit.entity.Item dropItem(Location loc, ItemStack item) {
        net.minecraft.server.ItemStack stack = new net.minecraft.server.ItemStack(
            item.getTypeId(),
            item.getAmount(),
            item.getDurability()
        );
        EntityItem entity = new EntityItem(this.world, loc.getX(), loc.getY(), loc.getZ(), stack);
        entity.pickupDelay = 10;
        this.world.addEntity(entity);
        // TODO this is inconsistent with how Entity.getBukkitEntity() works.
        // However, this entity is not at the moment backed by a server entity class so it may be left.
        return new CraftItem(this.world.getServer(), entity);
    }

    public org.bukkit.entity.Item dropItemNaturally(Location loc, ItemStack item) {
        double xs = this.world.random.nextFloat() * 0.7F + (1.0F - 0.7F) * 0.5D;
        double ys = this.world.random.nextFloat() * 0.7F + (1.0F - 0.7F) * 0.5D;
        double zs = this.world.random.nextFloat() * 0.7F + (1.0F - 0.7F) * 0.5D;
        loc = loc.clone();
        loc.setX(loc.getX() + xs);
        loc.setY(loc.getY() + ys);
        loc.setZ(loc.getZ() + zs);
        return dropItem(loc, item);
    }

    public Arrow spawnArrow(Location loc, Vector velocity, float speed, float spread) {
        EntityArrow arrow = new EntityArrow(this.world);
        arrow.setPositionRotation(loc.getX(), loc.getY(), loc.getZ(), 0, 0);
        this.world.addEntity(arrow);
        arrow.a(velocity.getX(), velocity.getY(), velocity.getZ(), speed, spread);
        return (Arrow) arrow.getBukkitEntity();
    }

    public @Nullable LivingEntity spawnCreature(Location loc, CreatureType creatureType) {
        LivingEntity creature;
        try {
            EntityLiving entityCreature = (EntityLiving) EntityTypes.a(creatureType.getName(), this.world);
            entityCreature.setPosition(loc.getX(), loc.getY(), loc.getZ());
            creature = (LivingEntity) CraftEntity.getEntity(this.server, entityCreature);
            this.world.addEntity(entityCreature, SpawnReason.CUSTOM);
        } catch (Exception e) {
            // if we fail, for any reason, return null.
            creature = null;
        }
        return creature;
    }

    public LightningStrike strikeLightning(Location loc) {
        EntityWeatherStorm lightning = new EntityWeatherStorm(this.world, loc.getX(), loc.getY(), loc.getZ());
        this.world.strikeLightning(lightning);
        return new CraftLightningStrike(this.server, lightning);
    }

    public LightningStrike strikeLightningEffect(Location loc) {
        EntityWeatherStorm lightning = new EntityWeatherStorm(this.world, loc.getX(), loc.getY(), loc.getZ(), true);
        this.world.strikeLightning(lightning);
        return new CraftLightningStrike(this.server, lightning);
    }

    public boolean generateTree(Location loc, TreeType type) {
        return generateTree(loc, type, this.world);
    }

    public boolean generateTree(Location loc, TreeType type, BlockChangeDelegate delegate) {
        return switch (type) {
            case BIG_TREE -> new WorldGenBigTree().generate(delegate, rand, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            case BIRCH -> new WorldGenForest().generate(delegate, rand, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            case REDWOOD -> new WorldGenTaiga2().generate(delegate, rand, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            case TALL_REDWOOD -> new WorldGenTaiga1().generate(delegate, rand, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            default -> new WorldGenTrees().generate(delegate, rand, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        };
    }

    public @Nullable TileEntity getTileEntityAt(final int x, final int y, final int z) {
        return this.world.getTileEntity(x, y, z);
    }

    public String getName() {
        return this.world.worldData.name;
    }

    @Deprecated
    public long getId() {
        return this.world.worldData.getSeed();
    }

    public UUID getUID() {
        return this.world.getUUID();
    }

    @Override
    public String toString() {
        return "CraftWorld{name=" + getName() + '}';
    }

    public long getTime() {
        long time = getFullTime() % 24000;
        if (time < 0) time += 24000;
        return time;
    }

    public void setTime(long time) {
        long margin = (time - getFullTime()) % 24000;
        if (margin < 0) margin += 24000;
        setFullTime(getFullTime() + margin);
    }

    public long getFullTime() {
        return this.world.getTime();
    }

    public void setFullTime(long time) {
        this.world.setTime(time);

        // Forces the client to update to the new time immediately
        for (Player p: getPlayers()) {
            CraftPlayer cp = (CraftPlayer) p;
            cp.getHandle().netServerHandler.sendPacket(new Packet4UpdateTime(cp.getHandle().getPlayerTime()));
        }
    }

    public boolean createExplosion(double x, double y, double z, float power) {
        return createExplosion(x, y, z, power, false);
    }

    public boolean createExplosion(double x, double y, double z, float power, boolean setFire) {
        return !this.world.createExplosion(null, x, y, z, power, setFire).wasCanceled;
    }

    public boolean createExplosion(Location loc, float power) {
        return createExplosion(loc, power, false);
    }

    public boolean createExplosion(Location loc, float power, boolean setFire) {
        return createExplosion(loc.getX(), loc.getY(), loc.getZ(), power, setFire);
    }

    public Environment getEnvironment() {
        return this.environment;
    }

    public void setEnvironment(Environment env) {
        if (this.environment != env) {
            this.environment = env;
            this.world.worldProvider = WorldProvider.byDimension(this.environment.getId());
        }
    }

    public Block getBlockAt(Location location) {
        return getBlockAt(location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public int getBlockTypeIdAt(Location location) {
        return getBlockTypeIdAt(location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public int getHighestBlockYAt(Location location) {
        return getHighestBlockYAt(location.getBlockX(), location.getBlockZ());
    }

    public Chunk getChunkAt(Location location) {
        return getChunkAt(location.getBlockX() >> 4, location.getBlockZ() >> 4);
    }

    public @Nullable ChunkGenerator getGenerator() {
        return this.generator;
    }

    public List<BlockPopulator> getPopulators() {
        return this.populators;
    }

    public Block getHighestBlockAt(int x, int z) {
        return getBlockAt(x, getHighestBlockYAt(x, z), z);
    }

    public Block getHighestBlockAt(Location location) {
        return getHighestBlockAt(location.getBlockX(), location.getBlockZ());
    }

    public Biome getBiome(int x, int z) {
        BiomeBase base = getHandle().getWorldChunkManager().getBiome(x, z);

        if (base == BiomeBase.RAINFOREST) {
            return Biome.RAINFOREST;
        } else if (base == BiomeBase.SWAMPLAND) {
            return Biome.SWAMPLAND;
        } else if (base == BiomeBase.SEASONAL_FOREST) {
            return Biome.SEASONAL_FOREST;
        } else if (base == BiomeBase.FOREST) {
            return Biome.FOREST;
        } else if (base == BiomeBase.SAVANNA) {
            return Biome.SAVANNA;
        } else if (base == BiomeBase.SHRUBLAND) {
            return Biome.SHRUBLAND;
        } else if (base == BiomeBase.TAIGA) {
            return Biome.TAIGA;
        } else if (base == BiomeBase.DESERT) {
            return Biome.DESERT;
        } else if (base == BiomeBase.PLAINS) {
            return Biome.PLAINS;
        } else if (base == BiomeBase.ICE_DESERT) {
            return Biome.ICE_DESERT;
        } else if (base == BiomeBase.TUNDRA) {
            return Biome.TUNDRA;
        } else if (base == BiomeBase.HELL) {
            return Biome.HELL;
        } else if (base == BiomeBase.SKY) {
            return Biome.SKY;
        }

        return null;
    }

    public double getTemperature(int x, int z) {
        return getHandle().getWorldChunkManager().a((double[])null, x, z, 1, 1)[0];
    }

    public double getHumidity(int x, int z) {
        return getHandle().getWorldChunkManager().getHumidity(x, z);
    }

    public List<Entity> getEntities() {
        List<Entity> list = new ArrayList<>();

        for (net.minecraft.server.Entity mcEnt : this.world.entityList) {
            Entity bukkitEntity = mcEnt.getBukkitEntity();

            // Assuming that bukkitEntity isn't null
            if (bukkitEntity != null) {
                list.add(bukkitEntity);
            }
        }

        return list;
    }

    public List<LivingEntity> getLivingEntities() {
        List<LivingEntity> list = new ArrayList<>();

        for (net.minecraft.server.Entity mcEnt : this.world.entityList) {
            Entity bukkitEntity = mcEnt.getBukkitEntity();

            // Assuming that bukkitEntity isn't null
            if (bukkitEntity instanceof LivingEntity livingEntity) {
                list.add(livingEntity);
            }
        }

        return list;
    }

    public List<Player> getPlayers() {
        List<Player> list = new ArrayList<>();

        for (net.minecraft.server.Entity mcEnt : this.world.entityList) {
            Entity bukkitEntity = mcEnt.getBukkitEntity();

            if (bukkitEntity instanceof Player) {
                list.add((Player) bukkitEntity);
            }
        }

        return list;
    }

    // Poseidon start - implement plugin messaging
    public void sendPluginMessage(Plugin source, String channel, byte[] message) {
        StandardMessenger.validatePluginMessage(this.server.getMessenger(), source, channel, message);

        for (Player player : getPlayers()) {
            player.sendPluginMessage(source, channel, message);
        }
    }

    public Set<String> getListeningPluginChannels() {
        Set<String> result = new HashSet<>();

        for (Player player : getPlayers()) {
            result.addAll(player.getListeningPluginChannels());
        }

        return result;
    }
    // Poseidon end

    public void save() {
        boolean oldSave = this.world.canSave;

        this.world.canSave = false;
        this.world.save(true, null);

        this.world.canSave = oldSave;
    }

    public boolean isAutoSave() {
        return !this.world.canSave;
    }

    public void setAutoSave(boolean value) {
        this.world.canSave = !value;
    }

    public boolean hasStorm() {
        return this.world.worldData.hasStorm();
    }

    public void setStorm(boolean hasStorm) {
        CraftServer server = this.world.getServer();

        WeatherChangeEvent weather = new WeatherChangeEvent(this, hasStorm);
        server.getPluginManager().callEvent(weather);
        if (!weather.isCancelled()) {
            this.world.worldData.setStorm(hasStorm);

            // These numbers are from Minecraft
            if (hasStorm) {
                setWeatherDuration(rand.nextInt(12000) + 12000);
            } else {
                setWeatherDuration(rand.nextInt(168000) + 12000);
            }
        }
    }

    public int getWeatherDuration() {
        return this.world.worldData.getWeatherDuration();
    }

    public void setWeatherDuration(int duration) {
        this.world.worldData.setWeatherDuration(duration);
    }

    public boolean isThundering() {
        return this.world.worldData.isThundering();
    }

    public void setThundering(boolean thundering) {
        CraftServer server = this.world.getServer();

        ThunderChangeEvent thunder = new ThunderChangeEvent(this, thundering);
        server.getPluginManager().callEvent(thunder);
        if (!thunder.isCancelled()) {
            this.world.worldData.setThundering(thundering);

            // These numbers are from Minecraft
            if (thundering) {
                setThunderDuration(rand.nextInt(12000) + 3600);
            } else {
                setThunderDuration(rand.nextInt(168000) + 12000);
            }
        }
    }

    public int getThunderDuration() {
        return this.world.worldData.getThunderDuration();
    }

    public void setThunderDuration(int duration) {
        this.world.worldData.setThunderDuration(duration);
    }

    public long getSeed() {
        return this.world.worldData.getSeed();
    }

    public boolean getPVP() {
        return this.world.pvpMode;
    }

    public void setPVP(boolean pvp) {
        this.world.pvpMode = pvp;
    }

    public void playEffect(Player player, Effect effect, int data) {
        playEffect(player.getLocation(), effect, data, 0);
    }

    public void playEffect(Location location, Effect effect, int data) {
        playEffect(location, effect, data, 64);
    }

    public void playEffect(Location location, Effect effect, int data, int radius) {
        int packetData = effect.getId();
        Packet61 packet = new Packet61(packetData, location.getBlockX(), location.getBlockY(), location.getBlockZ(), data);
        int distance;
        for (Player player : getPlayers()) {
            distance = (int) player.getLocation().distance(location);
            if (distance <= radius) {
                ((CraftPlayer) player).getHandle().netServerHandler.sendPacket(packet);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public <T extends Entity> T spawn(Location location, Class<T> clazz) throws IllegalArgumentException {
        if (location == null || clazz == null) {
            throw new IllegalArgumentException("Location or entity class cannot be null");
        }

        net.minecraft.server.Entity entity = null;

        double x = location.getX();
        double y = location.getY();
        double z = location.getZ();
        float pitch = location.getPitch();
        float yaw = location.getYaw();

        // order is important for some of these
        if (Boat.class.isAssignableFrom(clazz)) {
            entity = new EntityBoat(this.world, x, y, z);
        } else if (Egg.class.isAssignableFrom(clazz)) {
            entity = new EntityEgg(this.world, x, y, z);
        } else if (FallingSand.class.isAssignableFrom(clazz)) {
            entity = new EntityFallingSand(this.world, x, y, z, 0);
        } else if (Fireball.class.isAssignableFrom(clazz)) {
            entity = new EntityFireball(this.world);
            ((EntityFireball) entity).setPositionRotation(x, y, z, yaw, pitch);
            Vector direction = location.getDirection().multiply(10);
            ((EntityFireball) entity).setDirection(direction.getX(), direction.getY(), direction.getZ());
        } else if (Snowball.class.isAssignableFrom(clazz)) {
            entity = new EntitySnowball(this.world, x, y, z);
        } else if (Minecart.class.isAssignableFrom(clazz)) {

            if (PoweredMinecart.class.isAssignableFrom(clazz)) {
                entity = new EntityMinecart(this.world, x, y, z, CraftMinecart.Type.PoweredMinecart.getId());
            } else if (StorageMinecart.class.isAssignableFrom(clazz)) {
                entity = new EntityMinecart(this.world, x, y, z, CraftMinecart.Type.StorageMinecart.getId());
            } else {
                entity = new EntityMinecart(this.world, x, y, z, CraftMinecart.Type.Minecart.getId());
            }

        } else if (Arrow.class.isAssignableFrom(clazz)) {
            entity = new EntityArrow(this.world);
            entity.setPositionRotation(x, y, z, 0, 0);
        } else if (LivingEntity.class.isAssignableFrom(clazz)) {

            if (Chicken.class.isAssignableFrom(clazz)) {
                entity = new EntityChicken(this.world);
            } else if (Cow.class.isAssignableFrom(clazz)) {
                entity = new EntityCow(this.world);
            } else if (Creeper.class.isAssignableFrom(clazz)) {
                entity = new EntityCreeper(this.world);
            } else if (Ghast.class.isAssignableFrom(clazz)) {
                entity = new EntityGhast(this.world);
            } else if (Pig.class.isAssignableFrom(clazz)) {
                entity = new EntityPig(this.world);
            } else if (Player.class.isAssignableFrom(clazz)) {
                // need a net server handler for this one
            } else if (Sheep.class.isAssignableFrom(clazz)) {
                entity = new EntitySheep(this.world);
            } else if (Skeleton.class.isAssignableFrom(clazz)) {
                entity = new EntitySkeleton(this.world);
            } else if (Slime.class.isAssignableFrom(clazz)) {
                entity = new EntitySlime(this.world);
            } else if (Spider.class.isAssignableFrom(clazz)) {
                entity = new EntitySpider(this.world);
            } else if (Squid.class.isAssignableFrom(clazz)) {
                entity = new EntitySquid(this.world);
            } else if (Wolf.class.isAssignableFrom(clazz)) {
                entity = new EntityWolf(this.world);
            } else if (PigZombie.class.isAssignableFrom(clazz)) {
                entity = new EntityPigZombie(this.world);
            } else if (Zombie.class.isAssignableFrom(clazz)) {
                entity = new EntityZombie(this.world);
            }

            if (entity != null) {
                entity.setLocation(x, y, z, pitch, yaw);
            }

        } else if (Painting.class.isAssignableFrom(clazz)) {
            // negative
        } else if (TNTPrimed.class.isAssignableFrom(clazz)) {
            entity = new EntityTNTPrimed(this.world, x, y, z);
        } else if (Weather.class.isAssignableFrom(clazz)) {
            // not sure what this can do
            entity = new EntityWeatherStorm(this.world, x, y, z);
        } else if (LightningStrike.class.isAssignableFrom(clazz)) {
            // what is this, I don't even
        } else if (Fish.class.isAssignableFrom(clazz)) {
            // this is not a fish, it's a bobber, and it's probably useless
            entity = new EntityFish(this.world);
            entity.setLocation(x, y, z, pitch, yaw);
        }

        if (entity != null) {
            this.world.addEntity(entity);
            return (T) entity.getBukkitEntity();
        }

        throw new IllegalArgumentException("Cannot spawn an entity for " + clazz.getName());
    }

    public ChunkSnapshot getEmptyChunkSnapshot(int x, int z, boolean includeBiome, boolean includeBiomeTempRain) {
        return CraftChunk.getEmptyChunkSnapshot(x, z, this, includeBiome, includeBiomeTempRain);
    }

    public void setSpawnFlags(boolean allowMonsters, boolean allowAnimals) {
        this.world.setSpawnFlags(allowMonsters, allowAnimals);
    }

    public boolean getAllowAnimals() {
        return this.world.allowAnimals;
    }

    public boolean getAllowMonsters() {
        return this.world.allowMonsters;
    }

    public int getMaxHeight() {
        return 128;
    }

    public boolean getKeepSpawnInMemory() {
        return this.world.keepSpawnInMemory;
    }

    public void setKeepSpawnInMemory(boolean keepLoaded) {
        this.world.keepSpawnInMemory = keepLoaded;
        // Grab the worlds spawn chunk
        ChunkCoordinates chunkcoordinates = this.world.getSpawn();
        int chunkCoordX = chunkcoordinates.x >> 4;
        int chunkCoordZ = chunkcoordinates.z >> 4;
        //  Cycle through the 25x25 Chunks around it to load/unload the chunks.
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                if (keepLoaded) {
                    loadChunk(chunkCoordX + x, chunkCoordZ + z);
                } else {
                    if (isChunkLoaded(chunkCoordX + x, chunkCoordZ + z)) {
                        if (this.getHandle().getChunkAt(chunkCoordX + x, chunkCoordZ + z).isEmpty()) {
                            unloadChunk(chunkCoordX + x, chunkCoordZ + z, false);
                        } else {
                            unloadChunk(chunkCoordX + x, chunkCoordZ + z);
                        }
                    }
                }
            }
        }
    }

    // Poseidon start - PersistentDataContainer API
    @Override
    public PersistentDataContainer getPersistentDataContainer() {
        return getHandle().worldData.container;
    }
    // Poseidon end
}
