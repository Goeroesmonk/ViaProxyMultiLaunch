package net.lenni0451.multilaunch;

/**
 * Minimal logger so the core does not depend on slf4j, which old servers don't ship.
 */
public interface Log {

    void info(String message);

    void warn(String message);

    void error(String message, Throwable throwable);

    default void error(final String message) {
        this.error(message, null);
    }

}
