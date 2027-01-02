package org.bukkit;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.CreatureType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LightningStrike;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageRecipient;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Represents a world, which may contain entities, chunks and blocks
 */
public interface World extends PersistentDataHolder, PluginMessageRecipient { // Poseidon - extends PersistentDataHolder, PluginMessageRecipient

    /**
     * Gets the {@link Block} at the given coordinates
     *
     * @param x X-coordinate of the block
     * @param y Y-coordinate of the block
     * @param z Z-coordinate of the block
     * @return Block at the given coordinates
     * @see #getBlockTypeIdAt(int, int, int) Returns the current type ID of the block
     */
    Block getBlockAt(int x, int y, int z);

    /**
     * Gets the {@link Block} at the given {@link Location}
     *
     * @param location Location of the block
     * @return Block at the given location
     * @see #getBlockTypeIdAt(org.bukkit.Location) Returns the current type ID of the block
     */
    Block getBlockAt(Location location);

    /**
     * Gets the block type ID at the given coordinates
     *
     * @param x X-coordinate of the block
     * @param y Y-coordinate of the block
     * @param z Z-coordinate of the block
     * @return Type ID of the block at the given coordinates
     * @see #getBlockAt(int, int, int) Returns a live Block object at the given location
     */
    int getBlockTypeIdAt(int x, int y, int z);

    /**
     * Gets the block type ID at the given {@link Location}
     *
     * @param location Location of the block
     * @return Type ID of the block at the given location
     * @see #getBlockAt(org.bukkit.Location) Returns a live Block object at the given location
     */
    int getBlockTypeIdAt(Location location);

    /**
     * Gets the highest non-air coordinate at the given coordinates
     *
     * @param x X-coordinate of the blocks
     * @param z Z-coordinate of the blocks
     * @return Y-coordinate of the highest non-air block
     */
    int getHighestBlockYAt(int x, int z);

    /**
     * Gets the highest non-air coordinate at the given {@link Location}
     *
     * @param location Location of the blocks
     * @return Y-coordinate of the highest non-air block
     */
    int getHighestBlockYAt(Location location);

    /**
     * Gets the highest non-empty block at the given coordinates
     *
     * @param x X-coordinate of the block
     * @param z Z-coordinate of the block
     *
     * @return Highest non-empty block
     */
    Block getHighestBlockAt(int x, int z);

    /**
     * Gets the highest non-empty block at the given coordinates
     *
     * @param location Coordinates to get the highest block
     *
     * @return Highest non-empty block
     */
    Block getHighestBlockAt(Location location);

    /**
     * Gets the {@link Chunk} at the given coordinates
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @return Chunk at the given coordinates
     */
    Chunk getChunkAt(int x, int z);

    /**
     * Gets the {@link Chunk} at the given {@link Location}
     *
     * @param location Location of the chunk
     * @return Chunk at the given location
     */
    Chunk getChunkAt(Location location);

    /**
     * Gets the {@link Chunk} that contains the given {@link Block}
     *
     * @param block Block to get the containing chunk from
     * @return The chunk that contains the given block
     */
    Chunk getChunkAt(Block block);

    // Poseidon start - backport async chunk API
    /**
     * Gets the {@link Chunk} at the given coordinates.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param generate whether the chunk should be generated if it doesn't exist
     * @return the chunk, or {@code null} if it doesn't exist and should not be
     *     generated
     */
    @PoseidonBackport
    @Nullable Chunk getChunkAt(int x, int z, boolean generate);

    /**
     * Checks if the {@link Chunk} at the specified coordinates is generated,
     * without loading it.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @return {@code true} if the chunk is generated, otherwise {@code false}
     */
    @PoseidonBackport
    boolean isChunkGenerated(int x, int z);

    /**
     * Requests a {@link Chunk} to be loaded at the given {@link Location}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The callback will always be executed synchronously on the main thread.
     *
     * @param loc location of the chunk
     * @param cb callback to receive the chunk when it is loaded, or
     *     {@code null} if the chunk could not be loaded
     */
    @PoseidonBackport
    default void getChunkAtAsync(Location loc, Consumer<? super @Nullable Chunk> cb) {
        getChunkAtAsync(loc.getBlockX() >> 4, loc.getBlockZ() >> 4, true, cb);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given {@link Location}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The callback will always be executed synchronously on the main thread.
     *
     * @param loc location of the chunk
     * @param gen whether to generate the chunk if it doesn't exist
     * @param cb callback to receive the chunk when it is loaded, or
     *     {@code null} if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default void getChunkAtAsync(Location loc, boolean gen, Consumer<? super @Nullable Chunk> cb) {
        getChunkAtAsync(loc.getBlockX() >> 4, loc.getBlockZ() >> 4, gen, cb);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given {@link Location}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param loc location of the chunk
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsync(Location loc) {
        return getChunkAtAsync(loc.getBlockX() >> 4, loc.getBlockZ() >> 4, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given {@link Location}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param loc location of the chunk
     * @param gen whether to generate the chunk if it doesn't exist
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsync(Location loc, boolean gen) {
        return getChunkAtAsync(loc.getBlockX() >> 4, loc.getBlockZ() >> 4, gen);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given {@link Location}.
     * <p>
     * The chunk may be prioritised to be loaded above other chunks in queue.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param loc location of the chunk
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsyncUrgently(Location loc) {
        return getChunkAtAsync(loc.getBlockX() >> 4, loc.getBlockZ() >> 4, true, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given {@link Location}.
     * <p>
     * The chunk may be prioritised to be loaded above other chunks in queue.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param loc location of the chunk
     * @param gen whether to generate the chunk if it doesn't exist
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsyncUrgently(Location loc, boolean gen) {
        return getChunkAtAsync(loc.getBlockX() >> 4, loc.getBlockZ() >> 4, gen, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded containing the given {@link Block}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The callback will always be executed synchronously on the main thread.
     *
     * @param block block to get the containing chunk from
     * @param cb callback to receive the chunk when it is loaded, or
     *     {@code null} if the chunk could not be loaded
     */
    @PoseidonBackport
    default void getChunkAtAsync(Block block, Consumer<? super @Nullable Chunk> cb) {
        getChunkAtAsync(block.getX() >> 4, block.getZ() >> 4, true, cb);
    }

    /**
     * Requests a {@link Chunk} to be loaded containing the given {@link Block}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The callback will always be executed synchronously on the main thread.
     *
     * @param block block to get the containing chunk from
     * @param gen whether to generate the chunk if it doesn't exist
     * @param cb callback to receive the chunk when it is loaded, or
     *     {@code null} if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default void getChunkAtAsync(Block block, boolean gen, Consumer<? super @Nullable Chunk> cb) {
        getChunkAtAsync(block.getX() >> 4, block.getZ() >> 4, gen, cb);
    }

    /**
     * Requests a {@link Chunk} to be loaded containing the given {@link Block}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param block block to get the containing chunk from
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsync(Block block) {
        return getChunkAtAsync(block.getX() >> 4, block.getZ() >> 4, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded containing the given {@link Block}.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param block block to get the containing chunk from
     * @param gen whether to generate the chunk if it doesn't exist
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsync(Block block, boolean gen) {
        return getChunkAtAsync(block.getX() >> 4, block.getZ() >> 4, gen);
    }

    /**
     * Requests a {@link Chunk} to be loaded containing the given {@link Block}.
     * <p>
     * The chunk may be prioritised to be loaded above other chunks in queue.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param block block to get the containing chunk from
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsyncUrgently(Block block) {
        return getChunkAtAsync(block.getX() >> 4, block.getZ() >> 4, true, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded containing the given {@link Block}.
     * <p>
     * The chunk may be prioritised to be loaded above other chunks in queue.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param block block to get the containing chunk from
     * @param gen whether to generate the chunk if it doesn't exist
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsyncUrgently(Block block, boolean gen) {
        return getChunkAtAsync(block.getX() >> 4, block.getZ() >> 4, gen, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given coordinates.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The callback will always be executed synchronously on the main thread.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param cb callback to receive the chunk when it is loaded, or
     *     {@code null} if the chunk could not be loaded
     */
    @PoseidonBackport
    default void getChunkAtAsync(int x, int z, Consumer<? super @Nullable Chunk> cb) {
        getChunkAtAsync(x, z, true, cb);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given coordinates.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The callback will always be executed synchronously on the main thread.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param gen whether to generate the chunk if it doesn't exist
     * @param cb callback to receive the chunk when it is loaded, or
     *     {@code null} if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default void getChunkAtAsync(int x, int z, boolean gen, Consumer<? super @Nullable Chunk> cb) {
        getChunkAtAsync(x, z, gen, false, cb);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given coordinates.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The callback will always be executed synchronously on the main thread.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param gen whether to generate the chunk if it doesn't exist
     * @param urgent if {@code true}, the chunk may be prioritised to be loaded
     *     above other chunks in queue
     * @param cb callback to receive the chunk when it is loaded, or
     *     {@code null} if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    void getChunkAtAsync(int x, int z, boolean gen, boolean urgent, Consumer<? super @Nullable Chunk> cb);

    /**
     * Requests a {@link Chunk} to be loaded at the given coordinates.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsync(int x, int z) {
        return getChunkAtAsync(x, z, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given coordinates.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param gen whether to generate the chunk if it doesn't exist
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsync(int x, int z, boolean gen) {
        return getChunkAtAsync(x, z, gen, false);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given coordinates.
     * <p>
     * The chunk may be prioritised to be loaded above other chunks in queue.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsyncUrgently(int x, int z) {
        return getChunkAtAsync(x, z, true, true);
    }

    /**
     * Requests a {@link Chunk} to be loaded at the given coordinates.
     * <p>
     * This method makes no guarantee on how fast the chunk will load.
     * <p>
     * The future will always be completed on the main thread. Do not wait for it
     * on the main thread, as it will never complete in that case.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param gen whether to generate the chunk if it doesn't exist
     * @param urgent if {@code true}, the chunk may be prioritised to be loaded
     *     above other chunks in queue
     * @return a future that will be completed with the chunk, or {@code null}
     *     if the chunk does not exist or could not be loaded
     */
    @PoseidonBackport
    default CompletableFuture<@Nullable Chunk> getChunkAtAsync(int x, int z, boolean gen, boolean urgent) {
        CompletableFuture<@Nullable Chunk> result = new CompletableFuture<>();
        getChunkAtAsync(x, z, gen, urgent, result::complete);
        return result;
    }

    /**
     * Requests all chunks with X between {@code minX} and {@code maxX}, and Z
     * between {@code minZ} and {@code maxZ} to be loaded.
     * <p>
     * This method makes no guarantee on how fast the chunks will load.
     * <p>
     * The callback will always be executed synchronously on the main thread
     * when all requested chunks are loaded.
     *
     * @param minX minimum chunk X-coordinate
     * @param minZ minimum chunk Z-coordinate
     * @param maxX maximum chunk X-coordinate
     * @param maxZ maximum chunk Z-coordinate
     * @param urgent if {@code true}, the chunks may be prioritised to be loaded
     *     above other chunks in queue
     * @param cb callback to invoke when all chunks are loaded
     */
    @PoseidonBackport
    void getChunksAtAsync(int minX, int minZ, int maxX, int maxZ, boolean urgent, Runnable cb);

    /**
     * Adds a plugin ticket for the specified chunk, loading the chunk if it is
     * not already loaded.
     * <p>
     * A plugin ticket will prevent a chunk from unloading until it is
     * explicitly removed. A plugin instance may only have one ticket per chunk,
     * but each chunk can have multiple plugin tickets.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param plugin plugin which owns the ticket
     * @return {@code true} if a plugin ticket was added, {@code false} if the
     *     ticket already exists for the plugin
     * @throws IllegalStateException if the specified plugin is not enabled
     * @see #removePluginChunkTicket(int, int, Plugin)
     */
    @PoseidonBackport
    boolean addPluginChunkTicket(int x, int z, Plugin plugin);

    /**
     * Removes the specified plugin's ticket for the specified chunk.
     * <p>
     * A plugin ticket will prevent a chunk from unloading until it is
     * explicitly removed. A plugin instance may only have one ticket per chunk,
     * but each chunk can have multiple plugin tickets.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @param plugin plugin which owns the ticket
     * @return {@code true} if the plugin ticket was removed, {@code false} if
     *     there is no plugin ticket for the chunk
     * @see #addPluginChunkTicket(int, int, Plugin)
     */
    @PoseidonBackport
    boolean removePluginChunkTicket(int x, int z, Plugin plugin);

    /**
     * Removes all plugin tickets for the specified plugin.
     * <p>
     * A plugin ticket will prevent a chunk from unloading until it is
     * explicitly removed. A plugin instance may only have one ticket per chunk,
     * but each chunk can have multiple plugin tickets.
     *
     * @param plugin plugin to remove the tickets of
     * @see #addPluginChunkTicket(int, int, Plugin)
     * @see #removePluginChunkTicket(int, int, Plugin)
     */
    @PoseidonBackport
    void removePluginChunkTickets(Plugin plugin);

    /**
     * Retrieves a collection specifying which plugins have tickets for the
     * specified chunk. This collection is not updated when plugin tickets are
     * added or removed to the chunk.
     * <p>
     * A plugin ticket will prevent a chunk from unloading until it is
     * explicitly removed. A plugin instance may only have one ticket per chunk,
     * but each chunk can have multiple plugin tickets.
     *
     * @param x chunk X-coordinate
     * @param z chunk Z-coordinate
     * @return unmodifiable collection containing which plugins have tickets for
     *     the chunk
     * @see #addPluginChunkTicket(int, int, Plugin)
     * @see #removePluginChunkTicket(int, int, Plugin)
     */
    @PoseidonBackport
    Collection<Plugin> getPluginChunkTickets(int x, int z);

    /**
     * Returns a map of which plugins have tickets for what chunks. The returned
     * map is not updated when plugin tickets are added or removed to chunks. If
     * a plugin has no tickets, it will be absent from the map.
     * <p>
     * A plugin ticket will prevent a chunk from unloading until it is
     * explicitly removed. A plugin instance may only have one ticket per chunk,
     * but each chunk can have multiple plugin tickets.
     *
     * @return unmodifiable map containing which plugins have tickets for what
     *     chunks
     * @see #addPluginChunkTicket(int, int, Plugin)
     * @see #removePluginChunkTicket(int, int, Plugin)
     */
    @PoseidonBackport
    Map<Plugin, Collection<Chunk>> getPluginChunkTickets();
    // Poseidon end

    /**
     * Checks if the specified {@link Chunk} is loaded
     *
     * @param chunk The chunk to check
     * @return true if the chunk is loaded, otherwise false
     */
    boolean isChunkLoaded(Chunk chunk);

    /**
     * Gets an array of all loaded {@link Chunk}s
     *
     * @return Chunk[] containing all loaded chunks
     */
    Chunk[] getLoadedChunks();

    /**
     * Loads the specified {@link Chunk}
     *
     * @param chunk The chunk to load
     */
    void loadChunk(Chunk chunk);

    /**
     * Checks if the {@link Chunk} at the specified coordinates is loaded
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @return true if the chunk is loaded, otherwise false
     */
    boolean isChunkLoaded(int x, int z);

    /**
     * Loads the {@link Chunk} at the specified coordinates
     *
     * If the chunk does not exist, it will be generated.
     * This method is analogous to {@link #loadChunk(int, int, boolean)} where generate is true.
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     */
    void loadChunk(int x, int z);

    /**
     * Loads the {@link Chunk} at the specified coordinates
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @param generate Whether or not to generate a chunk if it doesn't already exist
     * @return true if the chunk has loaded successfully, otherwise false
     */
    boolean loadChunk(int x, int z, boolean generate);

    /**
     * Safely unloads and saves the {@link Chunk} at the specified coordinates
     *
     * This method is analogous to {@link #unloadChunk(int, int, boolean, boolean)} where safe and saveis true
     *
     * @param chunk the chunk to unload
     * @return true if the chunk has unloaded successfully, otherwise false
     */
    boolean unloadChunk(Chunk chunk);

    /**
     * Safely unloads and saves the {@link Chunk} at the specified coordinates
     *
     * This method is analogous to {@link #unloadChunk(int, int, boolean, boolean)} where safe and saveis true
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @return true if the chunk has unloaded successfully, otherwise false
     */
    boolean unloadChunk(int x, int z);

    /**
     * Safely unloads and optionally saves the {@link Chunk} at the specified coordinates
     *
     * This method is analogous to {@link #unloadChunk(int, int, boolean, boolean)} where save is true
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @param save Whether or not to save the chunk
     * @return true if the chunk has unloaded successfully, otherwise false
     */
    boolean unloadChunk(int x, int z, boolean save);

    /**
     * Unloads and optionally saves the {@link Chunk} at the specified coordinates
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @param save Controls whether the chunk is saved
     * @param safe Controls whether to unload the chunk when players are nearby
     * @return true if the chunk has unloaded successfully, otherwise false
     */
    boolean unloadChunk(int x, int z, boolean save, boolean safe);

    /**
     * Safely queues the {@link Chunk} at the specified coordinates for unloading
     *
     * This method is analogous to {@link #unloadChunkRequest(int, int, boolean)} where safe is true
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @return true is the queue attempt was successful, otherwise false
     */
    boolean unloadChunkRequest(int x, int z);

    /**
     * Queues the {@link Chunk} at the specified coordinates for unloading
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @param safe Controls whether to queue the chunk when players are nearby
     * @return Whether the chunk was actually queued
     */
    boolean unloadChunkRequest(int x, int z, boolean safe);

    /**
     * Regenerates the {@link Chunk} at the specified coordinates
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @return Whether the chunk was actually regenerated
     */
    boolean regenerateChunk(int x, int z);

    /**
     * Resends the {@link Chunk} to all clients
     *
     * @param x X-coordinate of the chunk
     * @param z Z-coordinate of the chunk
     * @return Whether the chunk was actually refreshed
     */
    boolean refreshChunk(int x, int z);

    /**
     * Drops an item at the specified {@link Location}
     *
     * @param location Location to drop the item
     * @param item ItemStack to drop
     * @return ItemDrop entity created as a result of this method
     */
    Item dropItem(Location location, ItemStack item);

    /**
     * Drops an item at the specified {@link Location} with a random offset
     *
     * @param location Location to drop the item
     * @param item ItemStack to drop
     * @return ItemDrop entity created as a result of this method
     */
    Item dropItemNaturally(Location location, ItemStack item);

    /**
     * Creates an {@link Arrow} entity at the given {@link Location}
     *
     * @param location Location to spawn the arrow
     * @param velocity Velocity to shoot the arrow in
     * @param speed Speed of the arrow. A recommend speed is 0.6
     * @param spread Spread of the arrow. A recommend spread is 12
     * @return Arrow entity spawned as a result of this method
     */
    Arrow spawnArrow(Location location, Vector velocity, float speed, float spread);

    /**
     * Creates a tree at the given {@link Location}
     *
     * @param location Location to spawn the tree
     * @param type Type of the tree to create
     * @return true if the tree was created successfully, otherwise false
     */
    boolean generateTree(Location location, TreeType type);

    /**
     * Creates a tree at the given {@link Location}
     *
     * @param loc Location to spawn the tree
     * @param type Type of the tree to create
     * @param delegate A class to call for each block changed as a result of this method
     * @return true if the tree was created successfully, otherwise false
     */
    boolean generateTree(Location loc, TreeType type, BlockChangeDelegate delegate);

    /**
     * Creates a creature at the given {@link Location}
     *
     * @param loc The location to spawn the creature
     * @param type The creature to spawn
     * @return Resulting LivingEntity of this method, or null if it was unsuccessful
     */
    @Nullable LivingEntity spawnCreature(Location loc, CreatureType type);

    /**
     * Strikes lightning at the given {@link Location}
     *
     * @param loc The location to strike lightning
     * @return
     */
    LightningStrike strikeLightning(Location loc);

    /**
     * Strikes lightning at the given {@link Location} without doing damage
     *
     * @param loc The location to strike lightning
     * @return
     */
    LightningStrike strikeLightningEffect(Location loc);

    /**
     * Get a list of all entities in this World
     *
     * @return A List of all Entities currently residing in this world
     */
    List<Entity> getEntities();

    /**
     * Get a list of all living entities in this World
     *
     * @return A List of all LivingEntities currently residing in this world
     */
    List<LivingEntity> getLivingEntities();

    /**
     * Get a list of all players in this World
     *
     * @return A list of all Players currently residing in this world
     */
    List<Player> getPlayers();

    /**
     * Gets the unique name of this world
     *
     * @return Name of this world
     */
    String getName();

    /**
     * Gets the Unique ID of this world
     *
     * @return Unique ID of this world.
     */
    UUID getUID();

    /**
     * Gets a semi-unique identifier for this world.
     *
     * While it is highly unlikely that this may be shared with another World,
     * it is not guaranteed to be unique
     *
     * @deprecated Replaced with {@link #getUID()}
     * @return Id of this world
     */
    @Deprecated
    long getId();

    /**
     * Gets the default spawn {@link Location} of this world
     *
     * @return The spawn location of this world
     */
    Location getSpawnLocation();

    // Poseidon start - backport setSpawnLocation overloads
    /**
     * Sets the spawn location of the world.
     * <p>
     * The world of the provided location must be equal to this world.
     *
     * @param location The {@link Location} to set the spawn for this world at.
     * @return True if it was successfully set.
     */
    @PoseidonBackport
    boolean setSpawnLocation(Location location);

    /**
     * Sets the spawn location of the world.
     *
     * @param x X coordinate
     * @param y Y coordinate
     * @param z Z coordinate
     * @param yaw the yaw
     * @return True if it was successfully set.
     */
    @PoseidonBackport
    boolean setSpawnLocation(int x, int y, int z, float yaw);
    // Poseidon end

    /**
     * Sets the spawn location of the world.
     *
     * @param x X coordinate
     * @param y Y coordinate
     * @param z Z coordinate
     * @return True if it was successfully set.
     */
    default boolean setSpawnLocation(int x, int y, int z) {
        return setSpawnLocation(x, y, z, 0.0F); // Poseidon - delegate
    }

    /**
     * Gets the relative in-game time of this world.
     *
     * The relative time is analogous to hours * 1000
     *
     * @return The current relative time
     * @see #getFullTime() Returns an absolute time of this world
     */
    long getTime();

    /**
     * Sets the relative in-game time on the server.
     *
     * The relative time is analogous to hours * 1000
     * <br /><br />
     * Note that setting the relative time below the current relative time will
     * actually move the clock forward a day. If you require to rewind time, please
     * see setFullTime
     *
     * @param time The new relative time to set the in-game time to (in hours*1000)
     * @see #setFullTime(long) Sets the absolute time of this world
     */
    void setTime(long time);

    /**
     * Gets the full in-game time on this world
     *
     * @return The current absolute time
     * @see #getTime() Returns a relative time of this world
     */
    long getFullTime();

    /**
     * Sets the in-game time on the server
     * <br /><br />
     * Note that this sets the full time of the world, which may cause adverse
     * effects such as breaking redstone clocks and any scheduled events
     *
     * @param time The new absolute time to set this world to
     * @see #setTime(long) Sets the relative time of this world
     */
    void setFullTime(long time);

    /**
     * Returns whether the world has an ongoing storm.
     *
     * @return Whether there is an ongoing storm
     */
    boolean hasStorm();

    /**
     * Set whether there is a storm. A duration will be set for the new
     * current conditions.
     *
     * @param hasStorm Whether there is rain and snow
     */
    void setStorm(boolean hasStorm);

    /**
     * Get the remaining time in ticks of the current conditions.
     *
     * @return Time in ticks
     */
    int getWeatherDuration();

    /**
     * Set the remaining time in ticks of the current conditions.
     *
     * @param duration Time in ticks
     */
    void setWeatherDuration(int duration);

    /**
     * Returns whether there is thunder.
     *
     * @return Whether there is thunder
     */
    boolean isThundering();

    /**
     * Set whether it is thundering.
     *
     * @param thundering Whether it is thundering
     */
    void setThundering(boolean thundering);

    /**
     * Get the thundering duration.
     *
     * @return Duration in ticks
     */
    int getThunderDuration();

    /**
     * Set the thundering duration.
     *
     * @param duration Duration in ticks
     */
    void setThunderDuration(int duration);

    /**
     * Creates explosion at given coordinates with given power
     *
     * @param x
     * @param y
     * @param z
     * @param power The power of explosion, where 4F is TNT
     * @return false if explosion was canceled, otherwise true
     */
    boolean createExplosion(double x, double y, double z, float power);

    /**
     * Creates explosion at given coordinates with given power and optionally setting
     * blocks on fire.
     *
     * @param x
     * @param y
     * @param z
     * @param power The power of explosion, where 4F is TNT
     * @param setFire Whether or not to set blocks on fire
     * @return false if explosion was canceled, otherwise true
     */
    boolean createExplosion(double x, double y, double z, float power, boolean setFire);

    /**
     * Creates explosion at given coordinates with given power
     *
     * @param loc
     * @param power The power of explosion, where 4F is TNT
     * @return false if explosion was canceled, otherwise true
     */
    boolean createExplosion(Location loc, float power);

    /**
     * Creates explosion at given coordinates with given power and optionally setting
     * blocks on fire.
     *
     * @param loc
     * @param power The power of explosion, where 4F is TNT
     * @param setFire Whether or not to set blocks on fire
     * @return false if explosion was canceled, otherwise true
     */
    boolean createExplosion(Location loc, float power, boolean setFire);

    /**
     * Gets the {@link Environment} type of this world
     *
     * @return This worlds Environment type
     */
    Environment getEnvironment();

    /**
     * Gets the Seed for this world.
     *
     * @return This worlds Seed
     */
    long getSeed();

    /**
     * Gets the current PVP setting for this world.
     * @return
     */
    boolean getPVP();

    /**
     * Sets the PVP setting for this world.
     * @param pvp True/False whether PVP should be Enabled.
     */
    void setPVP(boolean pvp);

    /**
     * Gets the chunk generator for this world
     *
     * @return ChunkGenerator associated with this world
     */
    @Nullable ChunkGenerator getGenerator();

    /**
     * Saves world to disk
     */
    void save();

    /**
     * Gets a list of all applied {@link BlockPopulator}s for this World
     *
     * @return List containing any or none BlockPopulators
     */
    List<BlockPopulator> getPopulators();

    /**
     * Spawn an entity of a specific class at the given {@link Location}
     *
     * @param location the {@link Location} to spawn the entity at
     * @param clazz the class of the {@link Entity} to spawn
     * @return an instance of the spawned {@link Entity}
     * @throws an {@link IllegalArgumentException} if either parameter is null or the {@link Entity} requested cannot be spawned
     */
    <T extends Entity> T spawn(Location location, Class<T> clazz) throws IllegalArgumentException;

    /**
     * Plays an effect to all players within a default radius around a given location.
     *
     * @param location the {@link Location} around which players must be to hear the sound
     * @param effect the {@link Effect}
     * @param data a data bit needed for the RECORD_PLAY, SMOKE, and STEP_SOUND sounds
     */
    void playEffect(Location location, Effect effect, int data);

    /**
     * Plays an effect to all players within a given radius around a location.
     *
     * @param location the {@link Location} around which players must be to hear the effect
     * @param effect the {@link Effect}
     * @param data a data bit needed for the RECORD_PLAY, SMOKE, and STEP effects
     * @param radius the radius around the location
     */
    void playEffect(Location location, Effect effect, int data, int radius);

    /**
     * Get empty chunk snapshot (equivalent to all air blocks), optionally including valid biome
     * data.  Used for representing an ungenerated chunk, or for fetching only biome data without loading a chunk.
     * @param x - chunk x coordinate
     * @param z - chunk z coordinate
     * @param includeBiome - if true, snapshot includes per-coordinate biome type
     * @param includeBiomeTempRain - if true, snapshot includes per-coordinate raw biome temperature and rainfall
     */
    ChunkSnapshot getEmptyChunkSnapshot(int x, int z, boolean includeBiome, boolean includeBiomeTempRain);

    /**
     * Sets the spawn flags for this.
     *
     * @param allowMonsters - if true, monsters are allowed to spawn in this world.
     * @param allowAnimals - if true, animals are allowed to spawn in this world.
     */
    void setSpawnFlags(boolean allowMonsters, boolean allowAnimals);

    /**
     * Gets whether animals can spawn in this world.
     *
     * @return whether animals can spawn in this world.
     */
    boolean getAllowAnimals();

    /**
     * Gets whether monsters can spawn in this world.
     *
     * @return whether monsters can spawn in this world.
     */
    boolean getAllowMonsters();

    /**
     * Gets the biome for the given block coordinates.
     *
     * It is safe to run this method when the block does not exist, it will not create the block.
     *
     * @param x X coordinate of the block
     * @param z Z coordinate of the block
     *
     * @return Biome of the requested block
     */
    Biome getBiome(int x, int z);

    /**
     * Gets the temperature for the given block coordinates.
     *
     * It is safe to run this method when the block does not exist, it will not create the block.
     *
     * @param x X coordinate of the block
     * @param z Z coordinate of the block
     *
     * @return Temperature of the requested block
     */
    double getTemperature(int x, int z);

    /**
     * Gets the humidity for the given block coordinates.
     *
     * It is safe to run this method when the block does not exist, it will not create the block.
     *
     * @param x X coordinate of the block
     * @param z Z coordinate of the block
     *
     * @return Humidity of the requested block
     */
    double getHumidity(int x, int z);

    /**
     * Gets the maximum height of this world.
     *
     * If the max height is 100, there are only blocks from y=0 to y=99.
     *
     * @return Maximum height of the world
     */
    int getMaxHeight();

    /**
     * Gets whether the world's spawn area should be kept loaded into memory or not.
     *
     * @return true if the world's spawn area will be kept loaded into memory.
     */
    boolean getKeepSpawnInMemory();

    /**
    * Sets whether the world's spawn area should be kept loaded into memory or not.
    *
    * @param keepLoaded if true then the world's spawn area will be kept loaded into memory.
    */
    void setKeepSpawnInMemory(boolean keepLoaded);

    /**
     * Gets whether or not the world will automatically save
     *
     * @return true if the world will automatically save, otherwise false
     */
    boolean isAutoSave();

    /**
     * Sets whether or not the world will automatically save
     *
     * @param value true if the world should automatically save, otherwise false
     */
    void setAutoSave(boolean value);

    /**
     * Represents various map environment types that a world may be
     */
    enum Environment {
        /**
         * Represents the "normal"/"surface world" map
         */
        NORMAL(0),
        /**
         * Represents a nether based map ("hell")
         */
        NETHER(-1),
        /**
         * Represents a sky-lands based map ("heaven")
         */
        SKYLANDS(1);

        private final int id;
        private static final Map<Integer, Environment> lookup = new HashMap<>();

        Environment(int id) {
            this.id = id;
        }

        /**
         * Gets the dimension ID of this environment
         *
         * @return dimension ID
         */
        public int getId() {
            return this.id;
        }

        public static @Nullable Environment getEnvironment(int id) {
            return lookup.get(id);
        }

        static {
            for (Environment env : values()) {
                lookup.put(env.getId(), env);
            }
        }
    }
}
