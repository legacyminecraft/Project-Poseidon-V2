package com.legacyminecraft.poseidon.command.brigadier;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

/**
 * A parsed argument whose final value is resolved after parsing of the whole
 * command has completed.
 * <p>
 * An argument type can parse into a resolver instead of a final value to
 * delay resolving the value until it is needed, for example because resolving
 * it depends on the source of the command.
 *
 * @param <T> the type of the resolved value
 */
public interface ArgumentResolver<T> {

    /**
     * Resolves the final value of the argument.
     *
     * @param sourceStack the source of the command, which may be used to
     *     resolve the value
     * @return the resolved value
     * @throws CommandSyntaxException if the value cannot be resolved
     */
    T resolve(CommandSourceStack sourceStack) throws CommandSyntaxException;
}
