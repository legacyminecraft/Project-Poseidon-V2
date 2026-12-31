package org.bukkit.event.block;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

/**
 * Called when a block is broken by a player.
 *<p />
 * Note:
 * Plugins wanting to simulate a traditional block drop should set the block to air and utilise their own methods for determining
 *   what the default drop for the block being broken is and what to do about it, if anything.
 *<p />
 * If a Block Break event is cancelled, the block will not break.
 */
public class BlockBreakEvent extends BlockEvent implements Cancellable {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private Player player;
    private boolean cancel;
    private boolean dropItems = true; // Poseidon

    public BlockBreakEvent(final Block theBlock, Player player) {
        super(Type.BLOCK_BREAK, theBlock);
        this.player = player;
        this.cancel = false;
    }

    /**
     * Gets the Player that is breaking the block involved in this event.
     *
     * @return The Player that is breaking the block involved in this event
     */
    public Player getPlayer() {
        return this.player;
    }

    // Poseidon start
    /**
     * Sets whether the block will attempt to drop items as it normally would.
     * <p>
     * If this is {@code false}, nothing dropped as a result of the break will
     * spawn. This includes the contents of containers, which are lost, and
     * drops of attached blocks that break along with the block.
     * {@link BlockDropItemEvent} is not called in this case.
     *
     * @param dropItems whether the block will attempt to drop items
     */
    @PoseidonBackport
    public void setDropItems(boolean dropItems) {
        this.dropItems = dropItems;
    }

    /**
     * Gets whether the block will attempt to drop items as it normally would.
     *
     * @return whether the block will attempt to drop items
     */
    @PoseidonBackport
    public boolean isDropItems() {
        return this.dropItems;
    }
    // Poseidon end

    public boolean isCancelled() {
        return this.cancel;
    }

    public void setCancelled(boolean cancel) {
        this.cancel = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
