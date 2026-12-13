package net.lenni0451.multilaunch;

import java.nio.file.Path;

/**
 * What the shared code needs from the server it runs on.
 */
public interface Platform {

    Log log();

    Path dataFolder();

    default Path configFile() {
        return this.dataFolder().resolve("config.yml");
    }

    /**
     * Stops the server this plugin/mod is running on. May be called from any thread.
     */
    void shutdown();

}
