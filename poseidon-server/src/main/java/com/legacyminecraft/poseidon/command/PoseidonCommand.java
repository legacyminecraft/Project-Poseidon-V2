package com.legacyminecraft.poseidon.command;

import com.legacyminecraft.poseidon.command.brigadier.CommandSourceStack;
import com.legacyminecraft.poseidon.command.brigadier.CommandSyntaxExceptionHandler;
import com.legacyminecraft.poseidon.command.brigadier.Commands;
import com.legacyminecraft.poseidon.command.brigadier.InternalBrigadierCommand;
import com.legacyminecraft.poseidon.config.PoseidonGlobalConfig;
import com.legacyminecraft.poseidon.config.PoseidonWorldConfig;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.server.World;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.util.permissions.DefaultPermissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class PoseidonCommand extends InternalBrigadierCommand {

    private static final String ROOT_PERMISSION = "poseidon.command.poseidon";
    private static final String RELOAD_PERMISSION = ROOT_PERMISSION + ".reload";
    private static final Logger log = LoggerFactory.getLogger(PoseidonCommand.class);

    public PoseidonCommand() {
        super(
                build(),
                CommandSyntaxExceptionHandler.sendSmartUsage(CommandSyntaxExceptionHandler.sendMessage()),
                "Commands specific to Project Poseidon.",
                List.of("project-poseidon", "projectposeidon")
        );
    }

    private static LiteralCommandNode<CommandSourceStack> build() {
        DefaultPermissions.registerPermission(ROOT_PERMISSION, "Allows access to /poseidon", PermissionDefault.OP);
        DefaultPermissions.registerPermission(RELOAD_PERMISSION, "Allows access to /poseidon reload", PermissionDefault.OP);

        return Commands.literal("poseidon")
                .requires(Commands.hasPermission(ROOT_PERMISSION))
                .then(Commands.literal("version")
                        .executes(PoseidonCommand::displayVersion))
                .then(Commands.literal("reload")
                        .requires(Commands.hasPermission(RELOAD_PERMISSION))
                        .executes(PoseidonCommand::reload))
                .build();
    }

    private static int displayVersion(CommandContext<CommandSourceStack> context) {
        context.getSource().getSender().sendMessage(ChatColor.GREEN + Bukkit.getVersionString());
        return Command.SINGLE_SUCCESS;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        try {
            PoseidonGlobalConfig.load();
            PoseidonWorldConfig.loadDefaults();
            Bukkit.getWorlds().stream().map(w -> ((CraftWorld) w).getHandle()).forEach(World::reloadConfig);
            context.getSource().getSender().sendMessage(ChatColor.GREEN + "Poseidon configuration reloaded.");
        } catch (Throwable e) {
            context.getSource().getSender().sendMessage(ChatColor.RED + "An error occurred while reloading the configuration");
            log.error("Failed to reload configuration", e);
        }

        return Command.SINGLE_SUCCESS;
    }
}
