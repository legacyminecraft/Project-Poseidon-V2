package org.bukkit.plugin.messaging;

import com.legacyminecraft.poseidon.PoseidonBackport;

/**
 * Thrown if a Plugin attempts to send a message on an unregistered channel.
 */
@PoseidonBackport
public class ChannelNotRegisteredException extends RuntimeException {
    public ChannelNotRegisteredException() {
        this("Attempted to send a plugin message through an unregistered channel.");
    }

    public ChannelNotRegisteredException(String channel) {
        super("Attempted to send a plugin message through the unregistered channel '" + channel + "'.");
    }
}
