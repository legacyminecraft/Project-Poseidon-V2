package com.legacyminecraft.poseidon.world.chunk;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Keeps track of which plugins prevent which chunks from being unloaded.
 */
public final class PluginChunkTickets {

    private final Long2ObjectMap<Set<Plugin>> tickets = new Long2ObjectOpenHashMap<>();

    public boolean add(long chunkPos, Plugin plugin) {
        return this.tickets.computeIfAbsent(chunkPos, _ -> new LinkedHashSet<>()).add(plugin);
    }

    public boolean remove(long chunkPos, Plugin plugin) {
        Set<Plugin> plugins = this.tickets.get(chunkPos);
        if (plugins == null || !plugins.remove(plugin)) {
            return false;
        }
        if (plugins.isEmpty()) {
            this.tickets.remove(chunkPos);
        }
        return true;
    }

    public boolean hasTickets(long chunkPos) {
        return this.tickets.containsKey(chunkPos);
    }

    public Set<Plugin> getPlugins(long chunkPos) {
        Set<Plugin> plugins = this.tickets.get(chunkPos);
        return plugins != null ? Set.copyOf(plugins) : Set.of();
    }

    public LongList getChunks(Plugin plugin) {
        LongList chunks = new LongArrayList();
        this.tickets.forEach((chunkPos, plugins) -> {
            if (plugins.contains(plugin)) {
                chunks.add(chunkPos);
            }
        });
        return chunks;
    }

    public Map<Plugin, LongList> getAll() {
        Map<Plugin, LongList> result = new HashMap<>();
        this.tickets.forEach((chunkPos, plugins) -> plugins.forEach(
                plugin -> result.computeIfAbsent(plugin, _ -> new LongArrayList()).add((long) chunkPos)));
        return result;
    }
}
