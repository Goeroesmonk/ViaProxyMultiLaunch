package net.lenni0451.multilaunch.paper;

import net.lenni0451.multilaunch.Log;
import net.lenni0451.multilaunch.MultiLaunch;
import net.lenni0451.multilaunch.Platform;
import org.bukkit.Bukkit;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.RemoteServerCommandEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Paper/Spigot entry point (plugin.yml). Only uses API that exists since Spigot 1.8.8.
 * Must not reference classes of any other platform.
 */
public class PaperMultiLaunch extends JavaPlugin implements Listener, Platform {

    private MultiLaunch multiLaunch;

    @Override
    public void onEnable() {
        this.multiLaunch = new MultiLaunch(this);
        this.multiLaunch.enable();
        this.getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        if (this.multiLaunch != null) this.multiLaunch.disable();
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onConsoleCommand(final ServerCommandEvent event) {
        //Only lines typed into the console: not command blocks, not RCON
        if (!(event.getSender() instanceof ConsoleCommandSender) || event instanceof RemoteServerCommandEvent) return;

        String local = this.multiLaunch.handleConsoleLine(event.getCommand());
        if (local == null) event.setCancelled(true);
        else event.setCommand(local);
    }

    @Override
    public Log log() {
        Logger logger = this.getLogger();
        return new Log() {
            @Override
            public void info(final String message) {
                logger.info(message);
            }

            @Override
            public void warn(final String message) {
                logger.warning(message);
            }

            @Override
            public void error(final String message, final Throwable throwable) {
                logger.log(Level.SEVERE, message, throwable);
            }
        };
    }

    @Override
    public Path dataFolder() {
        return this.getDataFolder().toPath();
    }

    @Override
    public void shutdown() {
        //Run on the main thread; if the plugin is already disabled, there is nothing left to stop
        if (this.isEnabled()) Bukkit.getScheduler().runTask(this, Bukkit::shutdown);
    }

}
