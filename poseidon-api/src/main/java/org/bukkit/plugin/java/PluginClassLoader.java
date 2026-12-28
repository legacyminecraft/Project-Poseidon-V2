package org.bukkit.plugin.java;

import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginDescriptionFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.commons.SimpleRemapper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.security.CodeSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.logging.Level;
import java.util.zip.ZipFile;

/**
 * A ClassLoader for plugins, to allow shared classes across multiple plugins
 */
public class PluginClassLoader extends URLClassLoader {

    // Poseidon start - class remapping
    // old class -> new class, nested classes have to be listed separately
    private static final Map<String, String> MAPPINGS = Map.of(
            "org/spongepowered/configurate/yaml/NodeStyle", "org/geysermc/configurate/yaml/NodeStyle",
            "org/spongepowered/configurate/yaml/YamlConfigurationFormat", "org/geysermc/configurate/yaml/YamlConfigurationFormat",
            "org/spongepowered/configurate/yaml/YamlConfigurationLoader", "org/geysermc/configurate/yaml/YamlConfigurationLoader",
            "org/spongepowered/configurate/yaml/YamlConfigurationLoader$Builder", "org/geysermc/configurate/yaml/YamlConfigurationLoader$Builder"
    );

    private static final Remapper REMAPPER = new SimpleRemapper(Opcodes.ASM9, MAPPINGS);
    // Poseidon end

    private final JavaPluginLoader loader;
    private final Map<String, Class<?>> classes = new HashMap<>();

    // Poseidon start
    public final JavaPlugin plugin;
    private final URL jarUrl;
    private final JarFile jar;
    private final Manifest manifest;
    // Poseidon end

    // Poseidon - change signature
    public PluginClassLoader(final JavaPluginLoader loader, final URL[] urls, final ClassLoader parent, final PluginDescriptionFile description) throws ReflectiveOperationException, IOException, URISyntaxException {
        super(urls, parent);

        this.loader = loader;
        // Poseidon start
        this.jarUrl = urls[0];
        this.jar = new JarFile(new File(this.jarUrl.toURI()), true, ZipFile.OPEN_READ, JarFile.runtimeVersion());
        this.manifest = this.jar.getManifest();

        Class<?> jarClass = Class.forName(description.getMain(), true, this);
        Class<? extends JavaPlugin> plugin = jarClass.asSubclass(JavaPlugin.class);
        Constructor<? extends JavaPlugin> constructor = plugin.getConstructor();
        this.plugin = constructor.newInstance();
        // Poseidon end
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        return findClass(name, true);
    }

    protected Class<?> findClass(String name, boolean checkGlobal) throws ClassNotFoundException {
        Class<?> result = this.classes.get(name);

        if (result == null) {
            if (checkGlobal) {
                result = this.loader.getClassByName(name);
            }

            if (result == null) {
                result = findJarClass(name); // Poseidon - class remapping

                if (result != null) {
                    this.loader.setClass(name, result);
                }
            }

            this.classes.put(name, result);
        }

        return result;
    }

    // Poseidon start - class remapping
    private Class<?> findJarClass(String name) throws ClassNotFoundException {
        String path = name.replace('.', '/') + ".class";
        JarEntry entry = this.jar.getJarEntry(path);
        if (entry == null) {
            return super.findClass(name);
        }

        byte[] classBytes;
        try (InputStream in = this.jar.getInputStream(entry)) {
            classBytes = in.readAllBytes();
        } catch (IOException e) {
            throw new ClassNotFoundException(name, e);
        }

        try {
            classBytes = remap(path, classBytes);
        } catch (Exception e) {
            Bukkit.getLogger().log(Level.SEVERE, "Error trying to remap class " + path, e);
        }

        int packageEnd = name.lastIndexOf('.');
        if (packageEnd != -1) {
            definePackageIfAbsent(name.substring(0, packageEnd));
        }

        CodeSource codeSource = new CodeSource(this.jarUrl, entry.getCodeSigners());
        return defineClass(name, classBytes, 0, classBytes.length, codeSource);
    }

    private void definePackageIfAbsent(String name) {
        if (getDefinedPackage(name) != null) {
            return;
        }

        try {
            if (this.manifest != null) {
                definePackage(name, this.manifest, this.jarUrl);
            } else {
                definePackage(name, null, null, null, null, null, null, null);
            }
        } catch (IllegalArgumentException e) {
            // Another thread may have defined the package in the meantime
            if (getDefinedPackage(name) == null) {
                throw e;
            }
        }
    }

    private static byte[] remap(String path, byte[] classBytes) {
        // A bundled copy of a mapped class has to keep the name it is loaded by
        if (MAPPINGS.containsKey(path.substring(0, path.length() - ".class".length()))) {
            return classBytes;
        }

        // Most classes don't reference any mapped classes, so avoid rewriting them
        String contents = new String(classBytes, StandardCharsets.ISO_8859_1);
        if (MAPPINGS.keySet().stream().noneMatch(contents::contains)) {
            return classBytes;
        }

        ClassReader reader = new ClassReader(classBytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassRemapper(writer, REMAPPER), 0);
        return writer.toByteArray();
    }

    @Override
    public void close() throws IOException {
        try (this.jar) {
            super.close();
        }
    }
    // Poseidon end

    public Set<String> getClasses() {
        return this.classes.keySet();
    }
}
