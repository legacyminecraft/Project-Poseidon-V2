package org.bukkit.event.block;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

import java.util.List;

/**
 * Called after a block is broken by a player, before its drops are spawned.
 * <p>
 * This event is not called if the {@link BlockBreakEvent} is cancelled or
 * {@link BlockBreakEvent#isDropItems()} is {@code false}. It is called even if
 * the block does not drop anything, for example when breaking glass. In this
 * case, {@link #getItems()} is empty.
 * <p>
 * The items include everything dropped as a result of the break, such as the
 * contents of containers and the drops of attached blocks that break along
 * with the block.
 * <p>
 * The block is already broken when this event is called, so
 * {@link #getBlock()} will be air in most cases. Use {@link #getBlockState()}
 * for information about the broken block.
 * <p>
 * If this event is cancelled, none of the items will drop.
 */
@PoseidonBackport
public class BlockDropItemEvent extends BlockEvent implements Cancellable {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final Player player;
    private final BlockState blockState;
    private final List<Item> items;
    private boolean cancelled;

    public BlockDropItemEvent(Block block, BlockState blockState, Player player, List<Item> items) {
        super(Type.FIXED_EVENT, block);
        this.blockState = blockState;
        this.player = player;
        this.items = items;
    }

    /**
     * Gets the state of the block before it was broken.
     *
     * @return the block state from before the block was broken
     */
    public BlockState getBlockState() {
        return this.blockState;
    }

    /**
     * Gets the player that broke the block.
     *
     * @return the player that broke the block
     */
    public Player getPlayer() {
        return this.player;
    }

    /**
     * Gets the items dropped by the block break.
     * <p>
     * This list is mutable. Removing an item from it will cause it to not
     * drop. Adding to the list is allowed.
     *
     * @return a mutable list of the items that will drop
     */
    public List<Item> getItems() {
        return this.items;
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
