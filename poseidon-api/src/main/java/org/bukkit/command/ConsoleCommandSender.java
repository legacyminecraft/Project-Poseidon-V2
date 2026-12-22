package org.bukkit.command;

import org.bukkit.ChatColor;
import org.bukkit.Server;
import org.bukkit.permissions.PermissibleBase;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * Represents CLI input from a console
 */
public class ConsoleCommandSender implements CommandSender {

    protected static final Object MESSAGE_SEND_LOCK = new Object(); // Poseidon

    private final Server server;
    private final PermissibleBase perm = new PermissibleBase(this);

    public ConsoleCommandSender(Server server) {
        this.server = server;
    }

    public void sendMessage(String message) {
        // Poseidon start
        synchronized (MESSAGE_SEND_LOCK) {
            System.out.println(ChatColor.stripColor(message));
        }
    }

    @Override
    public void sendMessage(String[] messages) {
        synchronized (MESSAGE_SEND_LOCK) {
            for (String message : messages) {
                sendMessage(message);
            }
        }
    }
    // Poseidon end

    public boolean isOp() {
        return true;
    }

    public void setOp(boolean value) {
        throw new UnsupportedOperationException("Cannot change operator status of server console");
    }

    public boolean isPlayer() {
        return false;
    }

    public Server getServer() {
        return this.server;
    }

    public boolean isPermissionSet(String name) {
        return this.perm.isPermissionSet(name);
    }

    public boolean isPermissionSet(Permission perm) {
        return this.perm.isPermissionSet(perm);
    }

    public boolean hasPermission(String name) {
        return this.perm.hasPermission(name);
    }

    public boolean hasPermission(Permission perm) {
        return this.perm.hasPermission(perm);
    }

    public PermissionAttachment addAttachment(Plugin plugin, String name, boolean value) {
        return this.perm.addAttachment(plugin, name, value);
    }

    public PermissionAttachment addAttachment(Plugin plugin) {
        return this.perm.addAttachment(plugin);
    }

    public @Nullable PermissionAttachment addAttachment(Plugin plugin, String name, boolean value, int ticks) {
        return this.perm.addAttachment(plugin, name, value, ticks);
    }

    public @Nullable PermissionAttachment addAttachment(Plugin plugin, int ticks) {
        return this.perm.addAttachment(plugin, ticks);
    }

    public void removeAttachment(PermissionAttachment attachment) {
        this.perm.removeAttachment(attachment);
    }

    public void recalculatePermissions() {
        this.perm.recalculatePermissions();
    }

    public Set<PermissionAttachmentInfo> getEffectivePermissions() {
        return this.perm.getEffectivePermissions();
    }

    public String getName() {
        return "CONSOLE";
    }
}
