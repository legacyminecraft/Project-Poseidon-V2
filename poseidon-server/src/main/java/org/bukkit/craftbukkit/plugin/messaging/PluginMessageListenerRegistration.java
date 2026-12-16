package org.bukkit.craftbukkit.plugin.messaging;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

@PoseidonBackport
public record PluginMessageListenerRegistration(
        Messenger messenger,
        Plugin owningPlugin,
        String channel,
        PluginMessageListener listener
) {
}
