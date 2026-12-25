package org.bukkit;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.entity.AnimalTamer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.permissions.ServerOperator;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.profile.PlayerProfile;
import org.jspecify.annotations.Nullable;

import java.util.UUID;
import java.util.function.Function;

/**
 * Represents an offline player.
 */
public interface OfflinePlayer extends ServerOperator, AnimalTamer, PersistentDataHolder { // Poseidon - extends AnimalTamer, PersistentDataHolder

    /**
     * Checks if this player is currently online
     *
     * @return true if they are online
     */
    boolean isOnline();

    // Poseidon start - backport OfflinePlayer API
    /**
     * Checks whether the connection to this player is still valid. This will
     * return true as long as this specific instance of the player is still
     * connected. This will return false after this instance has disconnected,
     * even if the same player has reconnected since.
     *
     * @return true if this player instance is connected
     */
    @PoseidonBackport
    boolean isConnected();
    // Poseidon end

    /**
     * Returns the name of this player
     *
     * @return Player name or null if we have not seen a name for this player yet
     */
    @Nullable String getName();

    // Poseidon start - profile API
    /**
     * Returns the UUID of this player
     *
     * @return Player UUID
     */
    @PoseidonBackport
    UUID getUniqueId();

    /**
     * Returns a copy of this player's profile
     *
     * @return the player's profile
     */
    @PoseidonBackport
    PlayerProfile getPlayerProfile();

    /**
     * Gets a {@link Player} object that this represents, if there is one
     * <p>
     * If the player is online, this will return that player. Otherwise,
     * it will return null.
     *
     * @return Online player
     */
    @PoseidonBackport
    @Nullable Player getPlayer();
    // Poseidon end

    /**
     * Checks if this player is banned or not
     *
     * @return true if banned, otherwise false
     */
    boolean isBanned();

    /**
     * Bans or unbans this player
     *
     * @param banned true if banned
     */
    void setBanned(boolean banned);

    /**
     * Checks if this player is whitelisted or not
     *
     * @return true if whitelisted
     */
    boolean isWhitelisted();

    /**
     * Sets if this player is whitelisted or not
     *
     * @param value true if whitelisted
     */
    void setWhitelisted(boolean value);

    // Poseidon start - backport OfflinePlayer API
    /**
     * Gets the first date and time that this player was witnessed on this
     * server.
     * <p>
     * If the player has never played before, this will return 0. Otherwise,
     * it will be the amount of milliseconds since midnight, January 1, 1970
     * UTC.
     *
     * @return Date of first log-in for this player, or 0
     */
    @PoseidonBackport
    long getFirstPlayed();

    /**
     * Checks if this player has played on this server before.
     *
     * @return True if the player has played before, otherwise false
     */
    @PoseidonBackport
    boolean hasPlayedBefore();

    /**
     * Gets the last date and time that this player logged into the server.
     * <p>
     * If the player has never played before, this will return 0. Otherwise,
     * it will be the amount of milliseconds since midnight, January 1, 1970
     * UTC.
     *
     * @return last login time
     */
    @PoseidonBackport
    long getLastLogin();

    /**
     * Gets the last date and time that this player was seen on the server.
     * <p>
     * If the player has never played before, this will return 0. If the
     * player is currently online, this will return the current time.
     * Otherwise it will be the amount of milliseconds since midnight,
     * January 1, 1970 UTC.
     *
     * @return last seen time
     */
    @PoseidonBackport
    long getLastSeen();

    /**
     * Gets the Location where the player will spawn at, {@code null} if they
     * don't have a valid respawn point.
     * <p>
     * Unlike online players, the location if found will not be loaded by
     * default.
     *
     * @return respawn location if exists, otherwise {@code null}.
     * @see #getRespawnLocation(boolean) for more fine-grained control over
     *     chunk loading and validation behaviour.
     */
    @PoseidonBackport
    default @Nullable Location getRespawnLocation() {
        return getRespawnLocation(false); // keep old behavior for offline players
    }

    /**
     * Gets the Location where the player will spawn at, {@code null} if they
     * don't have a valid respawn point.
     *
     * @param loadLocationAndValidate load the expected respawn location to
     *     retrieve the exact position of the spawn block and check if this
     *     position is still valid or not. Loading the location will induce a
     *     sync chunk load and must hence be used with caution.
     * @return respawn location if exists, otherwise {@code null}.
     */
    @PoseidonBackport
    @Nullable Location getRespawnLocation(boolean loadLocationAndValidate);

    /**
     * Gets the player's current location.
     *
     * @return the player's location, {@code null} if player hasn't ever
     *     played before.
     */
    @PoseidonBackport
    @Nullable Location getLocation();
    // Poseidon end

    // Poseidon start - offline inventory API
    /**
     * Uses this player's inventory and returns a value.
     * <p>
     * If the player is online, their live inventory is used. Otherwise, the
     * inventory is loaded from the player's stored data, and any changes are
     * saved once the function returns. If the function throws an exception,
     * changes to an offline player's inventory are discarded.
     * <p>
     * The inventory must not be used after the function has returned. The held
     * item slot is not stored, so it is always 0 for offline players.
     *
     * @param function the action to perform with the inventory
     * @return the value returned by the function
     * @param <T> the type of the returned value
     * @throws IllegalStateException if the player has never joined the server
     */
    <T extends @Nullable Object> T useInventory(Function<PlayerInventory, T> function);
    // Poseidon end

    // Poseidon start - PersistentDataContainer API
    /**
     * Uses this player's persistent data container and returns a value.
     * <p>
     * If the player is online, their live container is used. Otherwise, the
     * container is loaded from the player's stored data, and any changes are
     * saved once the function returns. If the function throws an exception,
     * changes to an offline player's container are discarded.
     * <p>
     * The container must not be used after the function has returned.
     *
     * @param function the action to perform with the persistent data container
     * @return the value returned by the function
     * @param <T> the type of the returned value
     * @throws IllegalStateException if the player has never joined the server
     */
    @Override
    <T extends @Nullable Object> T usePersistentDataContainer(Function<PersistentDataContainer, T> function);
    // Poseidon end
}
