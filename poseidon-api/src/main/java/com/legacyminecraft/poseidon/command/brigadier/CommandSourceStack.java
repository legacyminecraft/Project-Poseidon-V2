package com.legacyminecraft.poseidon.command.brigadier;

import org.bukkit.command.CommandSender;

/**
 * The source of a Brigadier command, holding the context in which the command
 * is executed.
 */
public interface CommandSourceStack {

    /**
     * Gets the sender that executed the command.
     *
     * @return the command sender
     */
    CommandSender getSender();
}
