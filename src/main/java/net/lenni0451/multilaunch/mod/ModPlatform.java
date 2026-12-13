package net.lenni0451.multilaunch.mod;

import net.lenni0451.multilaunch.ConsoleInterceptor;
import net.lenni0451.multilaunch.Log;
import net.lenni0451.multilaunch.MultiLaunch;
import net.lenni0451.multilaunch.Platform;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Shared platform for mod loaders (Fabric, Forge, NeoForge). Uses no Minecraft or loader classes,
 * so it works on every game version the loader supports:
 * - the launched server is stopped by a JVM shutdown hook (runs when the Minecraft server exits)
 * - this server is stopped with System.exit, which runs Minecraft's own shutdown hook (saves worlds)
 * - console input is filtered by replacing System.in, which the vanilla console reads
 * The entry point must run before the dedicated server starts its console thread.
 */
public final class ModPlatform implements Platform {

    private static boolean started;

    /**
     * @param environmentClass The loader's FMLEnvironment class (Forge/NeoForge), or null
     */
    public static synchronized void start(final String environmentClass) {
        if (started) return;
        started = true;
        if (!isDedicatedServer(environmentClass)) return;

        MultiLaunch multiLaunch = new MultiLaunch(new ModPlatform());
        multiLaunch.enable();
        ConsoleInterceptor.install(multiLaunch);
    }

    private static boolean isDedicatedServer(final String environmentClass) {
        ClassLoader loader = ModPlatform.class.getClassLoader();
        if (environmentClass != null) {
            try {
                Object dist = Class.forName(environmentClass, true, loader).getField("dist").get(null);
                return "DEDICATED_SERVER".equals(String.valueOf(dist));
            } catch (Throwable ignored) {
                //Fall through to the class check
            }
        }
        try {
            Class.forName("net.minecraft.client.main.Main", false, loader);
            return false;
        } catch (Throwable t) {
            return true;
        }
    }

    private final Logger logger = LogManager.getLogger("MultiLaunch");
    private final Log log = new Log() {
        @Override
        public void info(final String message) {
            ModPlatform.this.logger.info(message);
        }

        @Override
        public void warn(final String message) {
            ModPlatform.this.logger.warn(message);
        }

        @Override
        public void error(final String message, final Throwable throwable) {
            ModPlatform.this.logger.error(message, throwable);
        }
    };

    private ModPlatform() {
    }

    @Override
    public Log log() {
        return this.log;
    }

    @Override
    public Path dataFolder() {
        return Paths.get("config", "multilaunch");
    }

    @Override
    public void shutdown() {
        //Separate thread so the caller (e.g. mod loading) is not blocked while shutdown hooks run
        Thread thread = new Thread(() -> System.exit(0), "MultiLaunch-Shutdown");
        thread.start();
    }

}
