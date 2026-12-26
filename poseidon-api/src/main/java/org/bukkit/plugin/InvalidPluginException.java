package org.bukkit.plugin;

import org.jspecify.annotations.Nullable;

/**
 * Thrown when attempting to load an invalid Plugin file
 */
public class InvalidPluginException extends Exception {
    private static final long serialVersionUID = -8242141640709409542L;
    private final @Nullable Throwable cause;

    /**
     * Constructs a new InvalidPluginException based on the given Exception
     *
     * @param throwable Exception that triggered this Exception
     */
    public InvalidPluginException(@Nullable Throwable throwable) {
        this.cause = throwable;
    }

    // Poseidon start
    /**
     * Constructs a new InvalidPluginException with the given message
     *
     * @param message Message describing why the plugin is invalid
     */
    public InvalidPluginException(String message) {
        super(message);
        this.cause = null;
    }
    // Poseidon end

    /**
     * Constructs a new InvalidPluginException
     */
    public InvalidPluginException() {
        this.cause = null;
    }

    /**
     * If applicable, returns the Exception that triggered this Exception
     *
     * @return Inner exception, or null if one does not exist
     */
    @Override
    public @Nullable Throwable getCause() {
        return this.cause;
    }
}
