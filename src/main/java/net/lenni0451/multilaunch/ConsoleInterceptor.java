package net.lenni0451.multilaunch;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Console forwarding for platforms without a console command event (Fabric, Forge).
 * Replaces System.in: lines typed into the console are read here first, forwarded lines are
 * swallowed and everything else is passed on to the server's own console reader.
 * Must be installed before the server starts reading the console.
 */
public final class ConsoleInterceptor extends InputStream {

    private static final byte[] EOF = new byte[0];

    public static void install(final MultiLaunch multiLaunch) {
        InputStream original = System.in;
        ConsoleInterceptor interceptor = new ConsoleInterceptor();
        Charset charset = Charset.defaultCharset();
        Thread reader = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(original, charset))) {
                String line;
                while ((line = in.readLine()) != null) {
                    String local = multiLaunch.handleConsoleLine(line);
                    if (local != null) interceptor.queue.add((local + System.lineSeparator()).getBytes(charset));
                }
            } catch (IOException ignored) {
            }
            interceptor.queue.add(EOF);
        }, "MultiLaunch-Console");
        reader.setDaemon(true);
        reader.start();
        System.setIn(interceptor);
    }

    private final BlockingQueue<byte[]> queue = new LinkedBlockingQueue<>();
    private byte[] current = new byte[0];
    private int position;
    private boolean ended;

    private ConsoleInterceptor() {
    }

    private boolean fill() throws IOException {
        if (this.ended) return false;
        while (this.position >= this.current.length) {
            try {
                this.current = this.queue.take();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while reading the console", e);
            }
            this.position = 0;
            if (this.current == EOF) {
                this.ended = true;
                return false;
            }
        }
        return true;
    }

    @Override
    public synchronized int read() throws IOException {
        if (!this.fill()) return -1;
        return this.current[this.position++] & 0xFF;
    }

    @Override
    public synchronized int read(final byte[] b, final int off, final int len) throws IOException {
        if (len == 0) return 0;
        if (!this.fill()) return -1;
        int count = Math.min(len, this.current.length - this.position);
        System.arraycopy(this.current, this.position, b, off, count);
        this.position += count;
        return count;
    }

    @Override
    public synchronized int available() {
        return this.ended ? 0 : this.current.length - this.position;
    }

}
