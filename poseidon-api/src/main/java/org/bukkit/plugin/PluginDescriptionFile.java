package org.bukkit.plugin;

import com.legacyminecraft.poseidon.PoseidonBackport;
import com.legacyminecraft.poseidon.version.ApiVersion;
import org.bukkit.Bukkit;
import org.bukkit.permissions.Permission;
import org.jspecify.annotations.Nullable;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/**
 * Provides access to a Plugins description file, plugin.yaml
 */
public final class PluginDescriptionFile {
    private static final Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions())); // Poseidon - upgrade snakeyaml
    private String name = null;
    private String main = null;
    private List<String> depend = List.of(); // Poseidon - ArrayList -> List
    private List<String> softDepend = List.of(); // Poseidon - ArrayList -> List
    private List<String> loadBefore = List.of(); // Poseidon
    private String version = null;
    private @Nullable ApiVersion apiVersion = null; // Poseidon
    private @Nullable Object commands = null;
    private @Nullable String description = null;
    private @Nullable String prefix = null; // Poseidon
    private ArrayList<String> authors = new ArrayList<>();
    private @Nullable String website = null;
    //private boolean database = false; // Poseidon
    private PluginLoadOrder order = PluginLoadOrder.POSTWORLD;
    private ArrayList<Permission> permissions = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public PluginDescriptionFile(final InputStream stream) throws InvalidDescriptionException {
        loadMap((Map<String, Object>) yaml.load(stream));
    }

    /**
     * Loads a PluginDescriptionFile from the specified reader
     * @param reader
     */
    @SuppressWarnings("unchecked")
    public PluginDescriptionFile(final Reader reader) throws InvalidDescriptionException {
        loadMap((Map<String, Object>) yaml.load(reader));
    }

    /**
     * Creates a new PluginDescriptionFile with the given detailed
     *
     * @param pluginName Name of this plugin
     * @param mainClass Full location of the main class of this plugin
     */
    public PluginDescriptionFile(final String pluginName, final String pluginVersion, final String mainClass) {
        this.name = pluginName;
        this.version = pluginVersion;
        this.main = mainClass;
    }

    /**
     * Saves this PluginDescriptionFile to the given writer
     *
     * @param writer Writer to output this file to
     */
    public void save(Writer writer) {
        yaml.dump(saveMap(), writer);
    }

    /**
     * Returns the name of a plugin
     *
     * @return String name
     */
    public String getName() {
        return this.name;
    }

    /**
     * Returns the version of a plugin
     *
     * @return String name
     */
    public String getVersion() {
        return this.version;
    }

    /**
     * Returns the name of a plugin including the version
     *
     * @return String name
     */
    public String getFullName() {
        return this.name + " v" + this.version;
    }

    /**
     * Returns the main class for a plugin
     *
     * @return Java classpath
     */
    public String getMain() {
        return this.main;
    }

    public @Nullable Object getCommands() {
        return this.commands;
    }

    public List<String> getDepend() { // Poseidon - Object -> List<String>
        return this.depend;
    }

    public List<String> getSoftDepend() { // Poseidon - Object -> List<String>
        return this.softDepend;
    }

    // Poseidon start - backport loadbefore field
    @PoseidonBackport
    public List<String> getLoadBefore() {
        return this.loadBefore;
    }
    // Poseidon end

    public PluginLoadOrder getLoad() {
        return this.order;
    }

    /**
     * Gets the description of this plugin
     *
     * return Description of this plugin
     */
    public @Nullable String getDescription() {
        return this.description;
    }

    // Poseidon start - add API version field
    /**
     * Returns the API version of Poseidon this plugin was implemented against,
     * or null if not specified
     *
     * @return the API version
     */
    public @Nullable ApiVersion getApiVersion() {
        return this.apiVersion;
    }
    // Poseidon end

    // Poseidon start
    /**
     * Gets the token to prefix plugin-specific logging messages with
     *
     * @return the prefixed logging token
     */
    @PoseidonBackport
    public @Nullable String getPrefix() {
        return this.prefix;
    }
    // Poseidon end

    public ArrayList<String> getAuthors() {
        return this.authors;
    }

    public @Nullable String getWebsite() {
        return this.website;
    }

    // Poseidon start - remove built-in database
    /*public boolean isDatabaseEnabled() {
        return database;
    }

    public void setDatabaseEnabled(boolean database) {
        this.database = database;
    }*/
    // Poseidon end

    public ArrayList<Permission> getPermissions() {
        return this.permissions;
    }

    private void loadMap(Map<String, Object> map) throws InvalidDescriptionException {
        try {
            this.name = map.get("name").toString();

            if (!this.name.matches("^[A-Za-z0-9 _.-]+$")) {
                throw new InvalidDescriptionException("name '" + this.name + "' contains invalid characters.");
            }
        } catch (NullPointerException ex) {
            throw new InvalidDescriptionException(ex, "name is not defined");
        } catch (ClassCastException ex) {
            throw new InvalidDescriptionException(ex, "name is of wrong type");
        }

        try {
            this.version = map.get("version").toString();
        } catch (NullPointerException ex) {
            throw new InvalidDescriptionException(ex, "version is not defined");
        } catch (ClassCastException ex) {
            throw new InvalidDescriptionException(ex, "version is of wrong type");
        }

        try {
            this.main = map.get("main").toString();
            if (this.main.startsWith("org.bukkit.")) {
                throw new InvalidDescriptionException("main may not be within the org.bukkit namespace");
            }
        } catch (NullPointerException ex) {
            throw new InvalidDescriptionException(ex, "main is not defined");
        } catch (ClassCastException ex) {
            throw new InvalidDescriptionException(ex, "main is of wrong type");
        }

        if (map.containsKey("commands")) {
            try {
                this.commands = map.get("commands");
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "commands are of wrong type");
            }
        }

        if (map.containsKey("depend")) {
            try {
                this.depend = List.copyOf((List<String>) map.get("depend")); // Poseidon - immutable list
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "depend is of wrong type");
            }
        }

        if (map.containsKey("softdepend")) {
            try {
                this.softDepend = List.copyOf((List<String>) map.get("softdepend")); // Poseidon - immutable list
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "softdepend is of wrong type");
            }
        }

        // Poseidon start
        if (map.containsKey("loadbefore")) {
            try {
                this.loadBefore = List.copyOf((List<String>) map.get("loadbefore"));
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "loadbefore is of wrong type");
            }
        }
        // Poseidon end

        // Poseidon start - remove built-in database
        /*if (map.containsKey("database")) {
            try {
                database = (Boolean) map.get("database");
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "database is of wrong type");
            }
        }*/
        // Poseidon end

        if (map.containsKey("website")) {
            try {
                this.website = (String) map.get("website");
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "website is of wrong type");
            }
        }

        if (map.containsKey("description")) {
            try {
                this.description = (String) map.get("description");
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "description is of wrong type");
            }
        }

        // Poseidon start
        if (map.containsKey("api-version")) {
            try {
                this.apiVersion = ApiVersion.parseString((String) map.get("api-version"));
            } catch (Exception ex) {
                throw new InvalidDescriptionException(ex, "invalid api-version");
            }
        }

        if (map.containsKey("prefix")) {
            try {
                this.prefix = (String) map.get("prefix");
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "prefix is of wrong type");
            }
        }
        // Poseidon end

        if (map.containsKey("load")) {
            try {
                this.order = PluginLoadOrder.valueOf(((String)map.get("load")).toUpperCase().replaceAll("\\W", ""));
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "load is of wrong type");
            } catch (IllegalArgumentException ex) {
                throw new InvalidDescriptionException(ex, "load is not a valid choice");
            }
        }

        if (map.containsKey("author")) {
            try {
                String extra = (String) map.get("author");

                this.authors.add(extra);
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "author is of wrong type");
            }
        }

        if (map.containsKey("authors")) {
            try {
                ArrayList<String> extra = (ArrayList<String>) map.get("authors");

                this.authors.addAll(extra);
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "authors are of wrong type");
            }
        }

        if (map.containsKey("permissions")) {
            try {
                 Map<String, Map<String, Object>> perms = (Map<String, Map<String, Object>>) map.get("permissions");

                 loadPermissions(perms);
            } catch (ClassCastException ex) {
                throw new InvalidDescriptionException(ex, "permissions are of wrong type");
            }
        }
    }

    private Map<String, Object> saveMap() {
        Map<String, Object> map = new HashMap<>();

        map.put("name", this.name);
        map.put("main", this.main);
        map.put("version", this.version);
        //map.put("database", database); // Poseidon - remove built-in database
        map.put("order", this.order.toString());

        if (this.commands != null) {
            map.put("command", this.commands);
        }
        if (this.depend != null) {
            map.put("depend", this.depend);
        }
        if (this.softDepend != null) {
            map.put("softdepend", this.softDepend);
        }
        // Poseidon start
        if (this.loadBefore != null) {
            map.put("loadbefore", this.loadBefore);
        }
        // Poseidon end
        if (this.website != null) {
            map.put("website", this.website);
        }
        if (this.description != null) {
            map.put("description", this.description);
        }
        // Poseidon start
        if (this.apiVersion != null) {
            map.put("api-version", this.apiVersion.toString());
        }
        if (this.prefix != null) {
            map.put("prefix", this.prefix);
        }
        // Poseidon end

        if (this.authors.size() == 1) {
            map.put("author", this.authors.get(0));
        } else if (this.authors.size() > 1) {
            map.put("authors", this.authors);
        }

        return map;
    }

    private void loadPermissions(Map<String, Map<String, Object>> perms) {
        Set<String> keys = perms.keySet();

        for (String name : keys) {
            try {
                this.permissions.add(Permission.loadPermission(name, perms.get(name)));
            } catch (Throwable ex) {
                Bukkit.getServer().getLogger().log(Level.SEVERE, "Permission node '" + name + "' in plugin description file for " + getFullName() + " is invalid", ex);
            }
        }
    }
}
