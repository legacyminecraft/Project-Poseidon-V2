package com.legacyminecraft.poseidon.command.brigadier;

import org.bukkit.command.CommandSender;

final class SimpleCommandSourceStack implements CommandSourceStack {

    private final CommandSender sender;

    SimpleCommandSourceStack(CommandSender sender) {
        this.sender = sender;
    }

    @Override
    public CommandSender getSender() {
        return this.sender;
    }
}
