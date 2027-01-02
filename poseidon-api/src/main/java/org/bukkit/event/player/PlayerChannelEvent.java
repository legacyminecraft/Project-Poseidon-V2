package org.bukkit.event.player;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/**
 * This event is called after a player registers or unregisters a new plugin
 * channel.
 */
@PoseidonBackport
public abstract class PlayerChannelEvent extends PlayerEvent {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final String channel;

    public PlayerChannelEvent(Player player, String channel) {
        super(Type.FIXED_EVENT, player);
        this.channel = channel;
    }

    /**
     * Returns the plugin channel involved in this event.
     *
     * @return the plugin channel
     */
    public final String getChannel() {
        return this.channel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
