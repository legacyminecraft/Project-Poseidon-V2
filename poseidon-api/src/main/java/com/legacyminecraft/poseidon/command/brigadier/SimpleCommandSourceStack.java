package com.legacyminecraft.poseidon.command.brigadier;

import org.bukkit.command.CommandSender;

final class SimpleCommandSourceStack implements CommandSourceStack {

    private final CommandSender sender;
    private final BrigadierCommandExecutor command;

    SimpleCommandSourceStack(CommandSender sender, BrigadierCommandExecutor command) {
        this.sender = sender;
        this.command = command;
    }

    @Override
    public CommandSender getSender() {
        return this.sender;
    }

    @Override
    public BrigadierCommandExecutor getCommand() {
        return this.command;
    }
}
