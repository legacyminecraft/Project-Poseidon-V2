package org.bukkit.plugin.messaging;

import com.legacyminecraft.poseidon.PoseidonBackport;
import com.legacyminecraft.poseidon.network.connection.PlayerConnection;
import org.bukkit.entity.Player;

/**
 * A listener for a specific Plugin Channel, which will receive notifications
 * of messages sent from a client.
 */
@PoseidonBackport
@FunctionalInterface
public interface PluginMessageListener {

    /**
     * A method that will be invoked when a PluginMessageSource sends a plugin
     * message on a registered channel.
     * <p>
     * Only called for joined players.
     *
     * @param channel Channel that the message was sent through.
     * @param player Source of the message.
     * @param message The raw message that was sent.
     * @see #onPluginMessageReceived(String, PlayerConnection, byte[])
     */
    void onPluginMessageReceived(String channel, Player player, byte[] message);

    /**
     * A method that will be invoked when a PluginMessageSource sends a plugin
     * message on a registered channel.
     * <p>
     * Called for both joined players and connections that are still
     * logging in.
     *
     * @param channel Channel that the message was sent through.
     * @param connection Source of the message.
     * @param message The raw message that was sent.
     */
    default void onPluginMessageReceived(String channel, PlayerConnection connection, byte[] message) {
    }
}
