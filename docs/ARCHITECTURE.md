# Architecture

- `IVCore`: plugin lifecycle and service wiring.
- `IVAPI`: Java-facing access to registry, diagnostics and monitor values.
- `IVRegistry`: installed plugin inventory and declared dependencies.
- `IVDiagnostics`: dependency-cycle checks, missing dependencies, command declaration collisions, API-version hints, latest.log error grouping and crash-report discovery.
- `IVMonitor`: JVM memory, CPU when exposed by JVM, threads, worlds, loaded chunks, scheduler task count, MSPT/TPS estimate and lag samples.
- `IVSecurity`: SHA-256 baseline for plugin JARs and administrative audit log.
- `IVLifecycle`: guarded enable/disable and config reload commands.
- `IVStorage`: SQLite by default, optional MySQL/MariaDB, event history, JSON export and SQLite shutdown backup.
- `IVWeb`: embedded JDK HTTP server, token-authenticated JSON API and NetRunnerOS-inspired dashboard.

The `modules.yml` file declares enabled module slots. It does not turn every subsystem into an independently unloadable classloader module in this release.
