package com.legacyminecraft.poseidon.command.brigadier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

/**
 * A command executor that executes a Brigadier command tree.
 */
public class BrigadierCommandExecutor implements CommandExecutor {

    private final LiteralCommandNode<CommandSourceStack> node;
    private final CommandSyntaxExceptionHandler exceptionHandler;
    private final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();

    /**
     * Creates an executor that executes the given command tree, and sends the
     * message of any syntax exception to the sender in red.
     *
     * @param node the root node of the command tree
     */
    public BrigadierCommandExecutor(LiteralCommandNode<CommandSourceStack> node) {
        this(node, CommandSyntaxExceptionHandler.sendMessage());
    }

    /**
     * Creates an executor that executes the given command tree.
     *
     * @param node the root node of the command tree
     * @param exceptionHandler the handler for syntax exceptions thrown while
     *     parsing or executing the command
     */
    public BrigadierCommandExecutor(LiteralCommandNode<CommandSourceStack> node, CommandSyntaxExceptionHandler exceptionHandler) {
        this.node = node;
        this.exceptionHandler = exceptionHandler;
        this.dispatcher.getRoot().addChild(node);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        addLabel(label);
        String input = label + (args.length == 0 ? "" : " " + String.join(" ", args));
        ParseResults<CommandSourceStack> parse = this.dispatcher.parse(input, new SimpleCommandSourceStack(sender, this));
        try {
            this.dispatcher.execute(parse);
        } catch (CommandSyntaxException e) {
            this.exceptionHandler.handle(parse.getContext().build(input), e);
        }

        return true;
    }

    private synchronized void addLabel(String label) {
        if (this.dispatcher.getRoot().getChild(label) != null) {
            return;
        }

        LiteralCommandNode<CommandSourceStack> copy = new LiteralCommandNode<>(label, this.node.getCommand(),
                this.node.getRequirement(), this.node.getRedirect(), this.node.getRedirectModifier(), this.node.isFork());
        for (CommandNode<CommandSourceStack> child : this.node.getChildren()) {
            copy.addChild(child);
        }
        this.dispatcher.getRoot().addChild(copy);
    }

    /**
     * Gets the root node of the command tree this executor executes.
     *
     * @return the root node
     */
    public LiteralCommandNode<CommandSourceStack> getNode() {
        return this.node;
    }

    /**
     * Gets the dispatcher this executor uses to parse and execute the command.
     * <p>
     * Its root holds the command tree under every label the command has been
     * executed with.
     *
     * @return the dispatcher
     */
    public CommandDispatcher<CommandSourceStack> getDispatcher() {
        return this.dispatcher;
    }

    /**
     * Gets the handler for syntax exceptions thrown while parsing or executing
     * the command.
     *
     * @return the syntax exception handler
     */
    public CommandSyntaxExceptionHandler getExceptionHandler() {
        return this.exceptionHandler;
    }
}
