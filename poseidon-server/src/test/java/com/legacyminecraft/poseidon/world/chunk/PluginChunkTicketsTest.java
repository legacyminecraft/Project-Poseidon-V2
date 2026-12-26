package com.legacyminecraft.poseidon.world.chunk;

import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class PluginChunkTicketsTest {

    private final PluginChunkTickets tickets = new PluginChunkTickets();
    private final Plugin first = mock(Plugin.class);
    private final Plugin second = mock(Plugin.class);

    @Test
    void chunkHasTicketsUntilAllPluginsRemovedTheirs() {
        assertThat(this.tickets.add(1L, this.first)).isTrue();
        assertThat(this.tickets.add(1L, this.first)).isFalse();
        assertThat(this.tickets.add(1L, this.second)).isTrue();
        assertThat(this.tickets.getPlugins(1L)).containsExactlyInAnyOrder(this.first, this.second);

        assertThat(this.tickets.remove(1L, this.first)).isTrue();
        assertThat(this.tickets.remove(1L, this.first)).isFalse();
        assertThat(this.tickets.hasTickets(1L)).isTrue();
        assertThat(this.tickets.remove(1L, this.second)).isTrue();
        assertThat(this.tickets.hasTickets(1L)).isFalse();
    }

    @Test
    void listsChunksByPlugin() {
        this.tickets.add(1L, this.first);
        this.tickets.add(2L, this.first);
        this.tickets.add(2L, this.second);

        assertThat(this.tickets.getChunks(this.first).toLongArray()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(this.tickets.getAll()).containsOnlyKeys(this.first, this.second);
        assertThat(this.tickets.getAll().get(this.second).toLongArray()).containsExactly(2L);
    }
}
