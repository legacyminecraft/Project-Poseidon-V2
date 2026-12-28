package org.bukkit.craftbukkit.profile;

import com.google.common.base.MoreObjects;
import com.legacyminecraft.poseidon.PoseidonBackport;
import com.legacyminecraft.poseidon.profile.MinecraftProfile;
import org.bukkit.profile.PlayerProfile;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

@PoseidonBackport
public final class CraftPlayerProfile implements PlayerProfile {

    private MinecraftProfile profile;

    public CraftPlayerProfile(MinecraftProfile profile) {
        this.profile = profile;
    }

    @Override
    public @Nullable String getName() {
        return this.profile.name().isEmpty() ? null : this.profile.name();
    }

    @Override
    public UUID getUniqueId() {
        return this.profile.id();
    }

    @Override
    public boolean isOnlineProfile() {
        return this.profile.online();
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper(this)
                .add("profile", this.profile)
                .toString();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof CraftPlayerProfile that)) {
            return false;
        }
        return Objects.equals(this.profile, that.profile);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.profile);
    }
}
