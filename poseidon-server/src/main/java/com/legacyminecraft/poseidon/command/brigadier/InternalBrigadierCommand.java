package com.legacyminecraft.poseidon.command.brigadier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Collection;

public abstract class InternalBrigadierCommand extends Command {

    private final BrigadierCommandExecutor executor;

    public InternalBrigadierCommand(LiteralCommandNode<CommandSourceStack> node, CommandSyntaxExceptionHandler exceptionHandler, String description, Collection<String> aliases) {
        super(node.getName(), description, "/" + node.getName(), new ArrayList<>(aliases));
        this.executor = new BrigadierCommandExecutor(node, exceptionHandler);
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        return this.executor.onCommand(sender, this, commandLabel, args);
    }

    public CommandDispatcher<CommandSourceStack> getDispatcher() {
        return this.executor.getDispatcher();
    }
}
