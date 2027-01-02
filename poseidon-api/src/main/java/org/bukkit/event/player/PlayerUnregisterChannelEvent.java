package org.bukkit.event.player;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.entity.Player;

/**
 * This is called immediately after a player unregisters from a plugin
 * channel.
 * <p>
 * This event is not called for channels that the client unregisters before it
 * has finished logging in.
 */
@PoseidonBackport
public class PlayerUnregisterChannelEvent extends PlayerChannelEvent {

    public PlayerUnregisterChannelEvent(Player player, String channel) {
        super(player, channel);
    }
}
