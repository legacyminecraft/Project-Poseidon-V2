package org.bukkit.event.world;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.Location;
import org.bukkit.TreeType;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Event that is called when an organic structure attempts to grow
 * (Sapling {@literal ->} Tree), naturally or using bonemeal.
 */
@PoseidonBackport
public class StructureGrowEvent extends WorldEvent implements Cancellable {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final Location location;
    private final TreeType species;
    private final @Nullable Player player;
    private final List<BlockState> blocks;

    private boolean cancelled;

    public StructureGrowEvent(Location location, TreeType species, @Nullable Player player, List<BlockState> blocks) {
        super(Type.FIXED_EVENT, location.getWorld());
        this.location = location;
        this.species = species;
        this.player = player;
        this.blocks = blocks;
    }

    /**
     * Gets the location of the structure.
     *
     * @return Location of the structure
     */
    public Location getLocation() {
        return this.location.clone();
    }

    /**
     * Gets the species type (birch, normal, pine)
     *
     * @return Structure species
     */
    public TreeType getSpecies() {
        return this.species;
    }

    /**
     * Checks if structure was grown using bonemeal.
     *
     * @return {@code true} if the structure was grown using bonemeal.
     */
    public boolean isFromBonemeal() {
        return this.player != null;
    }

    /**
     * Gets the player that created the structure.
     *
     * @return Player that created the structure, {@code null} if was not
     *     created manually
     */
    public @Nullable Player getPlayer() {
        return this.player;
    }

    /**
     * Gets a list of all blocks associated with the structure.
     *
     * @return list of all blocks associated with the structure.
     */
    public List<BlockState> getBlocks() {
        return this.blocks;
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
