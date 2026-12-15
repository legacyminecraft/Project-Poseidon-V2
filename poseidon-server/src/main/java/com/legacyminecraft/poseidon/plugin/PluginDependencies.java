package com.legacyminecraft.poseidon.plugin;

import org.bukkit.plugin.PluginDescriptionFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class PluginDependencies {
    private PluginDependencies() {
    }

    static List<String> computeAffected(List<PluginDescriptionFile> loadOrder, String target) {
        Set<String> affected = new HashSet<>();
        affected.add(target);

        boolean changed;
        do {
            changed = false;
            for (PluginDescriptionFile description : loadOrder) {
                if (affected.contains(description.getName())) {
                    continue;
                }
                if (dependsOnAny(description, affected)) {
                    affected.add(description.getName());
                    changed = true;
                }
            }
        } while (changed);

        List<String> ordered = new ArrayList<>();
        for (PluginDescriptionFile description : loadOrder) {
            if (affected.contains(description.getName())) {
                ordered.add(description.getName());
            }
        }
        return ordered;
    }

    private static boolean dependsOnAny(PluginDescriptionFile description, Set<String> names) {
        List<String> depend = description.getDepend();
        List<String> softDepend = description.getSoftDepend();
        return (depend != null && depend.stream().anyMatch(names::contains))
                || (softDepend != null && softDepend.stream().anyMatch(names::contains));
    }
}
