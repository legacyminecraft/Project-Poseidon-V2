package org.bukkit.event.player;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.entity.Player;

/**
 * This is called immediately after a player registers for a plugin channel.
 * <p>
 * This event is not called for channels that the client registers before it
 * has finished logging in.
 */
@PoseidonBackport
public class PlayerRegisterChannelEvent extends PlayerChannelEvent {

    public PlayerRegisterChannelEvent(Player player, String channel) {
        super(player, channel);
    }
}
