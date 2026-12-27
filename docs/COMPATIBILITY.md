# Compatibility

- Target server: Paper 1.16.5.
- API compile dependency: `com.destroystokyo.paper:paper-api:1.16.5-R0.1-SNAPSHOT`.
- Bytecode target: Java 8.
- The implementation intentionally avoids NMS.
- Other Bukkit/Paper versions are not claimed as tested.

Some information cannot be accurately attributed to an individual plugin through Bukkit API: per-plugin CPU and heap usage, exact historical startup duration, all exceptions thrown by arbitrary plugins, and safe hot-unload. IV-PluginControl reports JVM-wide metrics and clearly labels checks that are heuristic or unavailable.
