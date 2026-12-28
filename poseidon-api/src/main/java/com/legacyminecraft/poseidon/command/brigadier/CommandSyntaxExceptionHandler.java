package com.legacyminecraft.poseidon.command.brigadier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Collection;

/**
 * Handles a {@link CommandSyntaxException} thrown while parsing or executing
 * a Brigadier command.
 */
@FunctionalInterface
public interface CommandSyntaxExceptionHandler {

    /**
     * Handles a syntax exception of a command.
     * <p>
     * If parsing failed, the context only holds the nodes and arguments that
     * were parsed before the failure.
     *
     * @param context the context of the command input
     * @param exception the exception that was thrown
     */
    void handle(CommandContext<CommandSourceStack> context, CommandSyntaxException exception);

    /**
     * Gets the default handler, which sends the message of the exception to
     * the sender in red.
     *
     * @return the default handler
     */
    static CommandSyntaxExceptionHandler sendMessage() {
        return (context, exception) -> context.getSource().getSender().sendMessage(ChatColor.RED + exception.getMessage());
    }

    /**
     * Gets a handler that sends the smart usage of the command to the sender
     * in red.
     * <p>
     * The usage is only sent if the command or its arguments are unknown, and
     * only includes the subcommands the sender can use. For any other
     * exception, or if the command was not matched or the sender cannot use
     * any of its subcommands, the fallback handler is called instead.
     *
     * @param fallback the handler to call if the usage is not sent
     * @return the smart usage handler
     */
    static CommandSyntaxExceptionHandler sendSmartUsage(CommandSyntaxExceptionHandler fallback) {
        return (context, exception) -> {
            CommandExceptionType type = exception.getType();
            if ((type != CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand()
                    && type != CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument())
                    || context.getNodes().isEmpty()) {
                fallback.handle(context, exception);
                return;
            }

            CommandDispatcher<CommandSourceStack> dispatcher = context.getRootNode() instanceof RootCommandNode<CommandSourceStack> root
                    ? new CommandDispatcher<>(root)
                    : new CommandDispatcher<>();
            CommandNode<CommandSourceStack> node = context.getNodes().getFirst().getNode();
            Collection<String> usages = dispatcher.getSmartUsage(node, context.getSource()).values();
            if (usages.isEmpty()) {
                fallback.handle(context, exception);
                return;
            }

            CommandSender sender = context.getSource().getSender();
            sender.sendMessage(ChatColor.RED + "Usage:");
            for (String usage : usages) {
                sender.sendMessage(ChatColor.RED + "/" + node.getName() + " " + usage);
            }
        };
    }
}
