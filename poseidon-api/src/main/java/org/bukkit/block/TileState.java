package org.bukkit.block;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.persistence.PersistentDataHolder;

/**
 * Represents the block state of a tile entity.
 */
@PoseidonBackport
public interface TileState extends BlockState, PersistentDataHolder {
}
