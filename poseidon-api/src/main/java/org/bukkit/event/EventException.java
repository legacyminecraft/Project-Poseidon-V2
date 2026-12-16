package org.bukkit.event;

import org.jspecify.annotations.Nullable;

public class EventException extends Exception {
    private static final long serialVersionUID = 3532808232324183999L;
    private final @Nullable Throwable cause;

    /**
     * Constructs a new EventException based on the given Exception
     *
     * @param throwable Exception that triggered this Exception
     */
    public EventException(Throwable throwable) {
        this.cause = throwable;
    }

    /**
     * Constructs a new EventException
     */
    public EventException() {
        this.cause = null;
    }

    /**
     * Constructs a new EventException with the given message
     */
    public EventException(Throwable cause, String message) {
        super(message);
        this.cause = cause;
    }

    /**
     * Constructs a new EventException with the given message
     */
    public EventException(String message) {
        super(message);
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
