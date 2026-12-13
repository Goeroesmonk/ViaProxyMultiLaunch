package net.lenni0451.multilaunch.viaproxy;

import net.lenni0451.lambdaevents.EventHandler;
import net.lenni0451.multilaunch.Log;
import net.lenni0451.multilaunch.MultiLaunch;
import net.lenni0451.multilaunch.Platform;
import net.raphimc.viaproxy.ViaProxy;
import net.raphimc.viaproxy.plugins.ViaProxyPlugin;
import net.raphimc.viaproxy.plugins.events.ConsoleCommandEvent;
import net.raphimc.viaproxy.util.logging.Logger;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * ViaProxy entry point (viaproxy.yml), the platform of the original plugin.
 * Keeps the original config location: multilaunch.yml in the ViaProxy folder.
 */
public class ViaProxyMultiLaunch extends ViaProxyPlugin implements Platform {

    private MultiLaunch multiLaunch;

    @Override
    public void onEnable() {
        this.multiLaunch = new MultiLaunch(this);
        this.multiLaunch.enable();
        ViaProxy.EVENT_MANAGER.register(this);
    }

    @Override
    public void onDisable() {
        if (this.multiLaunch != null) this.multiLaunch.disable();
    }

    @EventHandler
    public void onConsoleCommand(final ConsoleCommandEvent event) {
        String line = event.getCommand();
        if (event.getArgs().length != 0) line += " " + String.join(" ", event.getArgs());

        //ViaProxy can't rewrite a console line, so LocalCommandPrefix is not supported here (same as the original plugin)
        if (this.multiLaunch.forwardConsoleLine(line)) event.setCancelled(true);
    }

    @Override
    public Log log() {
        return new Log() {
            @Override
            public void info(final String message) {
                Logger.LOGGER.info(message);
            }

            @Override
            public void warn(final String message) {
                Logger.LOGGER.warn(message);
            }

            @Override
            public void error(final String message, final Throwable throwable) {
                Logger.LOGGER.error(message, throwable);
            }
        };
    }

    @Override
    public Path dataFolder() {
        return Paths.get(".");
    }

    @Override
    public Path configFile() {
        return Paths.get("multilaunch.yml");
    }

    @Override
    public void shutdown() {
        new Thread(() -> System.exit(0), "MultiLaunch-Shutdown").start();
    }

}
