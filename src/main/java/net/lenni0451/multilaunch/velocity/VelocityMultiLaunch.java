package net.lenni0451.multilaunch.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ConsoleCommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import net.lenni0451.multilaunch.Log;
import net.lenni0451.multilaunch.MultiLaunch;
import net.lenni0451.multilaunch.Platform;
import org.slf4j.Logger;

import java.nio.file.Path;

/**
 * Velocity entry point (velocity-plugin.json is generated from the annotation).
 * Only uses API that exists since Velocity 1.1.0. Must not reference classes of any other platform.
 */
@Plugin(
        id = "multilaunch",
        name = "MultiLaunch",
        version = "2.0",
        description = "Launch another server jar alongside Velocity",
        authors = {"Lenni0451"},
        url = "https://github.com/ViaVersionAddons/ViaProxyMultiLaunch"
)
public class VelocityMultiLaunch implements Platform {

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;
    private MultiLaunch multiLaunch;

    @Inject
    public VelocityMultiLaunch(final ProxyServer proxy, final Logger logger, @DataDirectory final Path dataDirectory) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onInitialize(final ProxyInitializeEvent event) {
        this.multiLaunch = new MultiLaunch(this);
        this.multiLaunch.enable();
    }

    @Subscribe
    public void onShutdown(final ProxyShutdownEvent event) {
        if (this.multiLaunch != null) this.multiLaunch.disable();
    }

    //"order" is deprecated in Velocity 3.3+ but still honored, and is the only option on older versions
    @SuppressWarnings("deprecation")
    @Subscribe(order = PostOrder.FIRST)
    public void onCommand(final CommandExecuteEvent event) {
        if (this.multiLaunch == null || !event.getResult().isAllowed()) return;
        if (!(event.getCommandSource() instanceof ConsoleCommandSource)) return;

        String local = this.multiLaunch.handleConsoleLine(event.getCommand());
        if (local == null) event.setResult(CommandExecuteEvent.CommandResult.denied());
        else if (!local.equals(event.getCommand())) event.setResult(CommandExecuteEvent.CommandResult.command(local));
    }

    @Override
    public Log log() {
        return new Log() {
            @Override
            public void info(final String message) {
                VelocityMultiLaunch.this.logger.info(message);
            }

            @Override
            public void warn(final String message) {
                VelocityMultiLaunch.this.logger.warn(message);
            }

            @Override
            public void error(final String message, final Throwable throwable) {
                VelocityMultiLaunch.this.logger.error(message, throwable);
            }
        };
    }

    @Override
    public Path dataFolder() {
        return this.dataDirectory;
    }

    @Override
    public void shutdown() {
        this.proxy.shutdown();
    }

}
