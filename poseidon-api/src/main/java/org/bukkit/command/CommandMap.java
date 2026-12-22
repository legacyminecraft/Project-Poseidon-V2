package org.bukkit.command;

import com.legacyminecraft.poseidon.PoseidonBackport;
import com.legacyminecraft.poseidon.command.brigadier.CommandSourceStack;
import com.legacyminecraft.poseidon.command.brigadier.CommandSyntaxExceptionHandler;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface CommandMap {

    /**
     * Registers all the commands belonging to a certain plugin.
     * Caller can use:-
     * command.getName() to determine the label registered for this command
     * command.getAliases() to determine the aliases which where registered
     *
     * @param fallbackPrefix a prefix which is prepended to each command with a ':' one or more times to make the command unique
     * @param commands a list of commands to register
     */
    void registerAll(String fallbackPrefix, List<Command> commands);

    /**
     * Registers a command. Returns true on success; false if name is already taken and fallback had to be used.
     * Caller can use:-
     * command.getName() to determine the label registered for this command
     * command.getAliases() to determine the aliases which where registered
     *
     * @param label the label of the command, without the '/'-prefix.
     * @param fallbackPrefix a prefix which is prepended to the command with a ':' one or more times to make the command unique
     * @param command the command to register
     * @return true if command was registered with the passed in label, false otherwise, which indicates the fallbackPrefix was used one or more times
     */
    boolean register(String label, String fallbackPrefix, Command command);

    /**
     * Registers a command. Returns true on success; false if name is already taken and fallback had to be used.
     * Caller can use:-
     * command.getName() to determine the label registered for this command
     * command.getAliases() to determine the aliases which where registered
     *
     * @param fallbackPrefix a prefix which is prepended to the command with a ':' one or more times to make the command unique
     * @param command the command to register, from which label is determined from the command name
     * @return true if command was registered with the passed in label, false otherwise, which indicates the fallbackPrefix was used one or more times
     */
    boolean register(String fallbackPrefix, Command command);

    // Poseidon start - brigadier command API
    /**
     * Registers a Brigadier command tree as a {@link PluginCommand} of a
     * plugin, labelled with the name of its root node.
     * <p>
     * If the name is already taken, the name of the plugin is prepended to it
     * with a ':' one or more times to make it unique.
     *
     * @param plugin the plugin that owns the command
     * @param node the root node of the command tree
     * @param description a brief description of the command
     * @return {@code true} if the command was registered with the name of the
     *     root node, {@code false} if the plugin name had to be prepended
     * @throws IllegalArgumentException if the plugin is {@code null}
     * @throws IllegalPluginAccessException if the plugin is not enabled
     */
    boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, String description);

    /**
     * Registers a Brigadier command tree as a {@link PluginCommand} of a
     * plugin, labelled with the name of its root node.
     * <p>
     * If the name is already taken, the name of the plugin is prepended to it
     * with a ':' one or more times to make it unique.
     *
     * @param plugin the plugin that owns the command
     * @param node the root node of the command tree
     * @param description a brief description of the command
     * @param aliases the aliases to register for the command
     * @return {@code true} if the command was registered with the name of the
     *     root node, {@code false} if the plugin name had to be prepended
     * @throws IllegalArgumentException if the plugin is {@code null}
     * @throws IllegalPluginAccessException if the plugin is not enabled
     */
    boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, String description, Collection<String> aliases);

    /**
     * Registers a Brigadier command tree as a {@link PluginCommand} of a
     * plugin, labelled with the name of its root node.
     * <p>
     * If the name is already taken, the name of the plugin is prepended to it
     * with a ':' one or more times to make it unique.
     *
     * @param plugin the plugin that owns the command
     * @param node the root node of the command tree
     * @param exceptionHandler the handler for syntax exceptions thrown while
     *     parsing or executing the command
     * @param description a brief description of the command
     * @return {@code true} if the command was registered with the name of the
     *     root node, {@code false} if the plugin name had to be prepended
     * @throws IllegalArgumentException if the plugin is {@code null}
     * @throws IllegalPluginAccessException if the plugin is not enabled
     */
    boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, CommandSyntaxExceptionHandler exceptionHandler, String description);

    /**
     * Registers a Brigadier command tree as a {@link PluginCommand} of a
     * plugin, labelled with the name of its root node.
     * <p>
     * If the name is already taken, the name of the plugin is prepended to it
     * with a ':' one or more times to make it unique.
     *
     * @param plugin the plugin that owns the command
     * @param node the root node of the command tree
     * @param exceptionHandler the handler for syntax exceptions thrown while
     *     parsing or executing the command
     * @param description a brief description of the command
     * @param aliases the aliases to register for the command
     * @return {@code true} if the command was registered with the name of the
     *     root node, {@code false} if the plugin name had to be prepended
     * @throws IllegalArgumentException if the plugin is {@code null}
     * @throws IllegalPluginAccessException if the plugin is not enabled
     */
    boolean register(Plugin plugin, LiteralCommandNode<CommandSourceStack> node, CommandSyntaxExceptionHandler exceptionHandler, String description, Collection<String> aliases);
    // Poseidon end

    /**
     * Looks for the requested command and executes it if found.
     *
     * @param cmdLine command + arguments. Example: "/test abc 123"
     * @return targetFound returns false if no target is found, true otherwise.
     * @throws CommandException Thrown when the executor for the given command fails with an unhandled exception
     */
    boolean dispatch(CommandSender sender, String cmdLine) throws CommandException;

    /**
     * Clears all registered commands.
     */
    void clearCommands();

    /**
     * Gets the command registered to the specified name
     *
     * @param name Name of the command to retrieve
     * @return Command with the specified name or null if a command with that label doesn't exist
     */
    @Nullable Command getCommand(String name);

    // Poseidon start - backport getKnownCommands
    /**
     * Gets the map of all known commands, keyed by their lowercase labels and
     * aliases.
     * <p>
     * The returned map is the live map backing this command map, so changes to
     * it affect which commands are registered.
     *
     * @return the map of known commands
     */
    @PoseidonBackport
    Map<String, Command> getKnownCommands();
    // Poseidon end
}
