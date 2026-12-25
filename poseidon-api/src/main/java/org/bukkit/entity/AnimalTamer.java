package org.bukkit.entity;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public interface AnimalTamer {

    // Poseidon start - backport AnimalTamer API
    /**
     * This is the name of the specified AnimalTamer.
     *
     * @return The name to reference on tamed animals or null if a name cannot
     *     be obtained
     */
    @PoseidonBackport
    @Nullable String getName();

    /**
     * This is the UUID of the specified AnimalTamer.
     *
     * @return The UUID to reference on tamed animals
     */
    @PoseidonBackport
    UUID getUniqueId();
    // Poseidon end
}
