package net.lenni0451.multilaunch;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Platform independent part: starts the second server jar, forwards console input to it
 * and stops it together with this server.
 */
public class MultiLaunch {

    private final Platform platform;
    private final Log logger;
    private MultiLaunchConfig config;
    private Process process;
    private OutputStream processInput;
    private Thread watchDogThread;
    private Thread shutdownHook;
    private volatile boolean stopping;

    public MultiLaunch(final Platform platform) {
        this.platform = platform;
        this.logger = platform.log();
    }

    public void enable() {
        try {
            this.config = MultiLaunchConfig.load(this.platform);
        } catch (Throwable t) {
            this.logger.error("Failed to load the MultiLaunch configuration! Stopping this server...", t);
            this.platform.shutdown();
            return;
        }

        File serverJarFile = new File(this.config.serverJar).getAbsoluteFile();
        if (!serverJarFile.isFile()) {
            this.logger.error("---------- MultiLaunch ----------");
            this.logger.error("Server jar file does not exist: " + serverJarFile);
            this.logger.error("Please set the correct path in " + this.platform.configFile().toAbsolutePath());
            this.logger.error("If this is your first time using the plugin, edit the configuration file and restart the server!");
            this.logger.error("Stopping this server...");
            this.platform.shutdown();
            return;
        }

        try {
            this.launch(serverJarFile);
        } catch (Throwable t) {
            this.logger.error("Failed to launch the server jar! Stopping this server...", t);
            this.platform.shutdown();
        }
    }

    private void launch(final File serverJarFile) throws IOException {
        List<String> arguments = new ArrayList<>();
        arguments.add(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java");
        arguments.addAll(this.config.jvmArguments);
        arguments.add("-jar");
        arguments.add(serverJarFile.getAbsolutePath());
        arguments.addAll(this.config.serverArguments);

        ProcessBuilder pb = new ProcessBuilder(arguments);
        pb.directory(serverJarFile.getParentFile());
        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        this.process = pb.start();
        this.processInput = this.process.getOutputStream();
        this.logger.info("Launched " + serverJarFile.getName());

        this.watchDogThread = new Thread(() -> {
            try {
                this.process.waitFor();
            } catch (InterruptedException e) {
                return;
            }
            if (this.stopping) return;
            this.logger.info("Launched server process stopped (exit code " + this.process.exitValue() + ")!");
            if (this.config.stopOnServerStop) {
                this.logger.info("Stopping this server...");
                this.platform.shutdown();
            }
        }, "MultiLaunch-WatchDog");
        this.watchDogThread.setDaemon(true);
        this.watchDogThread.start();

        //Fallback in case the server goes down without disabling plugins
        this.shutdownHook = new Thread(this::disable, "MultiLaunch-ShutdownHook");
        Runtime.getRuntime().addShutdownHook(this.shutdownHook);
    }

    /**
     * Stops the launched server, waiting up to the configured timeout.
     */
    public synchronized void disable() {
        if (this.process == null || !this.process.isAlive()) return;
        this.stopping = true;
        if (this.watchDogThread != null) this.watchDogThread.interrupt();
        if (this.shutdownHook != null && Thread.currentThread() != this.shutdownHook) {
            try {
                Runtime.getRuntime().removeShutdownHook(this.shutdownHook);
            } catch (IllegalStateException ignored) {
                //JVM is already shutting down
            }
        }

        this.logger.info("Stopping launched server (force shutdown after " + this.config.shutdownTimeout + " seconds)...");
        try {
            this.writeLine(this.config.stopCommand);
            if (!this.process.waitFor(this.config.shutdownTimeout, TimeUnit.SECONDS)) {
                this.logger.warn("Launched server did not stop within " + this.config.shutdownTimeout + " seconds, killing it!");
                this.process.destroyForcibly();
            }
        } catch (IOException e) {
            this.logger.error("Could not send the stop command, killing the launched server!", e);
            this.process.destroyForcibly();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            this.process.destroyForcibly();
        }
    }

    /**
     * Decides what to do with a line typed into this server's console.
     *
     * @param line The console line, without a leading slash
     * @return The command to run on this server, or {@code null} if it was forwarded to the launched server
     */
    public String handleConsoleLine(final String line) {
        if (this.config == null || !this.config.forwardConsole) return line;

        String prefix = this.config.localCommandPrefix;
        if (prefix != null && !prefix.isEmpty() && line.startsWith(prefix)) {
            return line.substring(prefix.length());
        }

        return this.forwardConsoleLine(line) ? null : line;
    }

    /**
     * Forwards a console line to the launched server, ignoring the local command prefix.
     *
     * @return If the line was forwarded. If not, this server should handle it
     */
    public boolean forwardConsoleLine(final String line) {
        if (this.config == null || !this.config.forwardConsole) return false;
        if (this.process == null || !this.process.isAlive()) return false;
        try {
            this.writeLine(line);
            return true;
        } catch (IOException e) {
            //If the server is not running, the input will be handled by this server
            return false;
        }
    }

    private synchronized void writeLine(final String line) throws IOException {
        this.processInput.write(line.getBytes(StandardCharsets.UTF_8));
        this.processInput.write('\n');
        this.processInput.flush();
    }

}
