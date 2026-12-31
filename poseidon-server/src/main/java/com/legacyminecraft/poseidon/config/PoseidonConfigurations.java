package com.legacyminecraft.poseidon.config;

import com.legacyminecraft.poseidon.config.constraint.Max;
import com.legacyminecraft.poseidon.config.constraint.Min;
import com.legacyminecraft.poseidon.config.constraint.Positive;
import com.legacyminecraft.poseidon.config.constraint.PositiveOrZero;
import com.legacyminecraft.poseidon.config.type.Duration;
import com.legacyminecraft.poseidon.config.type.InetAddressSerializer;
import net.minecraft.server.World;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.CraftWorld;
import org.geysermc.configurate.yaml.BlankLineStyle;
import org.geysermc.configurate.yaml.NodeStyle;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.spongepowered.configurate.loader.HeaderMode;
import org.spongepowered.configurate.objectmapping.ObjectMapper;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

import java.util.function.Consumer;

public final class PoseidonConfigurations {

    public static final String CONFIG_FOLDER = "config";
    public static final String GLOBAL_CONFIG_FILE_NAME = "global-config.yml";
    public static final String WORLD_DEFAULTS_FILE_NAME = "world-defaults.yml";
    public static final String WORLD_CONFIG_FILE_NAME = "world-config.yml";

    public static void reload() {
        PoseidonGlobalConfig.load();
        PoseidonWorldConfig.loadDefaults();
        Bukkit.getWorlds().stream().map(w -> ((CraftWorld) w).getHandle()).forEach(World::reloadConfig);
    }

    public static YamlConfigurationLoader.Builder createLoaderBuilder() {
        return YamlConfigurationLoader.builder()
                .indent(2)
                .nodeStyle(NodeStyle.BLOCK)
                .blankLineStyle(BlankLineStyle.ROOT_CHILDREN)
                .headerMode(HeaderMode.PRESET)
                .commentsEnabled(true)
                .defaultOptions(opt -> opt.serializers(registerSerializers()));
    }

    private static Consumer<TypeSerializerCollection.Builder> registerSerializers() {
        return builder -> builder
                .register(Duration.SERIALIZER)
                .register(InetAddressSerializer.INSTANCE)
                .registerAnnotatedObjects(ObjectMapper.factoryBuilder()
                        .addConstraint(Positive.class, Number.class, new Positive.Factory())
                        .addConstraint(PositiveOrZero.class, Number.class, new PositiveOrZero.Factory())
                        .addConstraint(Min.class, Number.class, new Min.Factory())
                        .addConstraint(Max.class, Number.class, new Max.Factory())
                        .build());
    }
}
