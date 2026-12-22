package org.bukkit.command;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.Server;
import org.bukkit.permissions.Permissible;

public interface CommandSender extends Permissible {

    /**
     * Sends this sender a message
     *
     * @param message Message to be displayed
     */
    void sendMessage(String message);

    // Poseidon start
    /**
     * Sends this sender multiple messages
     *
     * @param messages An array of messages to be displayed
     */
    @PoseidonBackport
    void sendMessage(String[] messages);
    // Poseidon end

    /**
     * Returns the server instance that this command is running on
     *
     * @return Server instance
     */
    Server getServer();

    /**
     * Gets the name of this command sender
     *
     * @return Name of the sender
     */
    String getName();
}
