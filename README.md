# MultiLaunch (ViaProxy, Paper, Velocity, Fabric, Forge, NeoForge)

Based on [ViaProxyMultiLaunch](https://github.com/ViaVersionAddons/ViaProxyMultiLaunch) by Lenni0451, extended to more platforms.
It launches a second server jar alongside your server or proxy, which helps when your host only lets you run one jar.
You need a spare port for the second server.

One jar works on every platform below. Each loader reads its own metadata file and ignores the others.

| Platform | Install to | Config file | Supported versions |
|---|---|---|---|
| ViaProxy | `plugins/` | `multilaunch.yml` (same as before) | 3.3.3 and newer |
| Paper / Spigot / Bukkit | `plugins/` | `plugins/MultiLaunch/config.yml` | 1.8.8 and newer |
| Velocity | `plugins/` | `plugins/multilaunch/config.yml` | 1.1.0 and newer (incl. 3.x, 4.x) |
| Fabric / Quilt | `mods/` | `config/multilaunch/config.yml` | Any Minecraft version Fabric supports, loader 0.4.0+ |
| Forge | `mods/` | `config/multilaunch/config.yml` | 1.13 and newer (not 1.12 and older) |
| NeoForge | `mods/` | `config/multilaunch/config.yml` | All versions |

The jar is compiled for Java 8, so it runs on whatever Java version your server uses.
On Fabric, Forge and NeoForge it only runs on dedicated servers. It does nothing on a client and isn't needed there.

## Usage
1. Put `MultiLaunch-2.0.jar` in the folder from the table above.
2. Start the server once. This creates the config file.
   The server stops right away because the jar isn't set yet. Like the original, the host shuts down whenever the second jar can't be launched.
3. Set `ServerJar`. The path is relative to the server's root folder. Keep the second server in its own folder.
4. Restart.

## Console
With `ForwardConsole: true`, every line you type in the console goes to the launched server.
To run a command on this server instead, start the line with `LocalCommandPrefix` (default `!`). For example, `!list` runs `list` here.
If the launched server isn't running, lines are handled locally.

How it works on each platform:
- **ViaProxy:** same as the original plugin. Every line is forwarded; `LocalCommandPrefix` is not supported because ViaProxy can't rewrite a console line.
- **Paper / Spigot:** console commands are intercepted. Command blocks and RCON are not forwarded.
- **Velocity:** console commands are intercepted. Commands that other plugins run as the console are forwarded too, because Velocity can't tell them apart from typed input.
- **Fabric / Forge / NeoForge:** these loaders have no console event, so the mod reads `System.in` before Minecraft does. This works with the vanilla console, which is what hosting panels use.
  If a Forge version reads the terminal directly through JLine (this happens when you run it in a real terminal window), forwarding may not work there.

## Stopping
- When this server stops, it sends `StopCommand` to the launched server and waits up to `ShutdownTimeout` seconds before killing it.
- When the launched server stops and `StopOnServerStop` is true, this server stops too.
  On Fabric, Forge and NeoForge this goes through a normal JVM exit, which runs Minecraft's own shutdown (worlds are saved).

## Differences from the original ViaProxy plugin
- Existing ViaProxy setups keep working: same `multilaunch.yml`, and `StopViaProxyOnServerStop` is still accepted.
- On other platforms the config lives in the plugin/mod's config folder, and the option is called `StopOnServerStop`.
- `LocalCommandPrefix` is new (not on ViaProxy).

## Build
Gradle downloads JDK 21 if you don't have it. The build compiles against the oldest supported APIs (Spigot 1.8.8, Velocity 1.1.0) with Java 8 as the target.

```
./gradlew build
```

The jar is written to `build/libs/`.
