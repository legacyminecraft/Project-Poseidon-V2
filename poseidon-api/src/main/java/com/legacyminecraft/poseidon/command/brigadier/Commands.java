package com.legacyminecraft.poseidon.command.brigadier;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.concurrent.Executor;
import java.util.function.Predicate;

/**
 * Utility methods for building Brigadier command trees with a
 * {@link CommandSourceStack} source.
 */
public final class Commands {

    private Commands() {
    }

    /**
     * Creates a builder for a literal command node.
     *
     * @param literal the literal that has to be typed to match the node
     * @return a new literal argument builder
     */
    public static LiteralArgumentBuilder<CommandSourceStack> literal(String literal) {
        return LiteralArgumentBuilder.literal(literal);
    }

    /**
     * Creates a builder for an argument command node.
     *
     * @param name the name of the argument
     * @param type the type of the argument
     * @param <T> the type the argument is parsed into
     * @return a new required argument builder
     */
    public static <T> RequiredArgumentBuilder<CommandSourceStack, T> argument(String name, ArgumentType<T> type) {
        return RequiredArgumentBuilder.argument(name, type);
    }

    /**
     * Creates a predicate that tests whether the sender of a command source
     * has a permission, for use as a node requirement.
     *
     * @param permission the permission to test for
     * @return a predicate that tests for the permission
     */
    public static Predicate<CommandSourceStack> hasPermission(String permission) {
        return source -> source.getSender().hasPermission(permission);
    }

    /**
     * Wraps a command so that it is executed asynchronously.
     * <p>
     * The returned command submits the given command to the executor and
     * succeeds immediately, so the return value of the given command is
     * discarded. Any syntax exception it throws is passed to the exception
     * handler of the command, which is called by the executor.
     *
     * @param executor the executor that executes the command
     * @param command the command to execute asynchronously
     * @return a command that executes the given command asynchronously
     */
    public static Command<CommandSourceStack> async(Executor executor, Command<CommandSourceStack> command) {
        return context -> {
            executor.execute(() -> {
                try {
                    command.run(context);
                } catch (CommandSyntaxException e) {
                    context.getSource().getCommand().getExceptionHandler().handle(context, e);
                }
            });
            return Command.SINGLE_SUCCESS;
        };
    }
}
