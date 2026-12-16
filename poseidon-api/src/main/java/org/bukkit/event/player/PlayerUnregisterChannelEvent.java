package org.bukkit.event.player;

import com.legacyminecraft.poseidon.PoseidonBackport;
import com.legacyminecraft.poseidon.network.connection.PlayerConnection;

/**
 * This event is fired when a {@link PlayerConnection} unregisters for a plugin
 * channel.
 */
@PoseidonBackport
public class PlayerUnregisterChannelEvent extends PlayerChannelEvent {

    public PlayerUnregisterChannelEvent(PlayerConnection connection, String channel) {
        super(connection, channel);
    }
}
