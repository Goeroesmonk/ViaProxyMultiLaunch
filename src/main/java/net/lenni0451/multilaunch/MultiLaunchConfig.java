package net.lenni0451.multilaunch;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The configuration. The commented default file is copied from the jar on first start.
 * It is read with a small YAML subset parser because Fabric and Forge servers don't ship SnakeYAML.
 * Supported: "Key: value", quoted values, "- item" lists, "[a, b]" lists and # comments.
 */
public class MultiLaunchConfig {

    public String serverJar = "other/server.jar";
    public List<String> jvmArguments = Collections.singletonList("-DIReallyKnowWhatIAmDoingISwear");
    public List<String> serverArguments = Collections.singletonList("nogui");
    public boolean forwardConsole = true;
    public String localCommandPrefix = "!";
    public int shutdownTimeout = 60;
    public String stopCommand = "stop";
    public boolean stopOnServerStop = true;

    public static MultiLaunchConfig load(final Platform platform) throws IOException {
        Path file = platform.configFile().toAbsolutePath();
        if (!Files.exists(file)) {
            Files.createDirectories(file.getParent());
            try (InputStream in = MultiLaunchConfig.class.getResourceAsStream("/multilaunch.yml")) {
                if (in == null) throw new IOException("Default config missing from the jar");
                Files.copy(in, file);
            }
        }

        Map<String, Object> map = parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        MultiLaunchConfig config = new MultiLaunchConfig();
        config.serverJar = string(map, "ServerJar", config.serverJar);
        config.jvmArguments = list(map, "JvmArguments", config.jvmArguments);
        config.serverArguments = list(map, "ServerArguments", config.serverArguments);
        config.forwardConsole = bool(map, "ForwardConsole", config.forwardConsole);
        config.localCommandPrefix = string(map, "LocalCommandPrefix", config.localCommandPrefix);
        config.shutdownTimeout = integer(map, "ShutdownTimeout", config.shutdownTimeout);
        config.stopCommand = string(map, "StopCommand", config.stopCommand);
        //"StopViaProxyOnServerStop" is the option name used by the original ViaProxy plugin
        config.stopOnServerStop = bool(map, "StopViaProxyOnServerStop", config.stopOnServerStop);
        config.stopOnServerStop = bool(map, "StopOnServerStop", config.stopOnServerStop);
        return config;
    }

    static Map<String, Object> parse(final String yaml) throws IOException {
        Map<String, Object> map = new HashMap<>();
        List<String> currentList = null;
        int lineNumber = 0;
        for (String rawLine : yaml.split("\r?\n")) {
            lineNumber++;
            String line = stripComment(rawLine).trim();
            if (line.isEmpty()) continue;

            if (line.startsWith("-")) {
                if (currentList == null) throw new IOException("Line " + lineNumber + ": list item without a key");
                currentList.add(unquote(line.substring(1).trim()));
                continue;
            }

            int colon = line.indexOf(':');
            if (colon <= 0) throw new IOException("Line " + lineNumber + ": expected 'Key: value'");
            String key = line.substring(0, colon).trim();
            String value = line.substring(colon + 1).trim();
            if (value.isEmpty()) {
                currentList = new ArrayList<>();
                map.put(key, currentList);
            } else if (value.startsWith("[") && value.endsWith("]")) {
                currentList = null;
                List<String> list = new ArrayList<>();
                String inner = value.substring(1, value.length() - 1).trim();
                if (!inner.isEmpty()) {
                    for (String item : inner.split(",")) list.add(unquote(item.trim()));
                }
                map.put(key, list);
            } else {
                currentList = null;
                map.put(key, unquote(value));
            }
        }
        return map;
    }

    private static String stripComment(final String line) {
        char quote = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '#' && (i == 0 || Character.isWhitespace(line.charAt(i - 1)))) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static String unquote(final String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            if ((first == '"' || first == '\'') && value.charAt(value.length() - 1) == first) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static String string(final Map<String, Object> map, final String key, final String def) {
        Object value = map.get(key);
        return value instanceof String ? (String) value : def;
    }

    private static boolean bool(final Map<String, Object> map, final String key, final boolean def) {
        Object value = map.get(key);
        if ("true".equals(value)) return true;
        if ("false".equals(value)) return false;
        return def;
    }

    private static int integer(final Map<String, Object> map, final String key, final int def) {
        try {
            return Integer.parseInt(String.valueOf(map.get(key)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<String> list(final Map<String, Object> map, final String key, final List<String> def) {
        Object value = map.get(key);
        if (value instanceof List) return (List<String>) value;
        if (value instanceof String) return Arrays.asList((String) value);
        return def;
    }

}
