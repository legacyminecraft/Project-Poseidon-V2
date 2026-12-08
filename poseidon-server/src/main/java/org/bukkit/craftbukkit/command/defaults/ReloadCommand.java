package org.bukkit.craftbukkit.command.defaults;

import com.legacyminecraft.poseidon.command.ConfirmationTracker;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;

import java.util.Arrays;

public class ReloadCommand extends Command {
    private final ConfirmationTracker confirmation = new ConfirmationTracker(30_000, 3); // Poseidon

    public ReloadCommand(String name) {
        super(name);
        this.description = "Reloads the server configuration and plugins";
        this.usageMessage = "/reload";
        this.setPermission("bukkit.command.reload");
        this.setAliases(Arrays.asList("rl"));
    }

    @Override
    public boolean execute(CommandSender sender, String currentAlias, String[] args) {
        // Poseidon start
        if (!(sender instanceof ConsoleCommandSender)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used from the console.");
            return true;
        }

        if (!testPermission(sender)) return true;

        // The console types commands without the leading slash
        int remaining = confirmation.run(sender.getName());
        if (remaining > 0) {
            sender.sendMessage(ChatColor.YELLOW + "Reloading restarts every plugin and can break the ones that don't support it.");
            sender.sendMessage(ChatColor.YELLOW + "To reload a single plugin use poseidon plugin reload <name> instead.");
            sender.sendMessage(ChatColor.YELLOW + "Run " + ChatColor.WHITE + currentAlias + ChatColor.YELLOW + " " + remaining + " more time" + (remaining == 1 ? "" : "s")
                    + " (each within " + confirmation.windowSeconds() + " seconds of the last) to confirm.");
            return true;
        }
        // Poseidon end

        Bukkit.reload();
        sender.sendMessage(ChatColor.GREEN + "Reload complete.");

        return true;
    }
}
