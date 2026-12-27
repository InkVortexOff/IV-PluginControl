# Security model
- Web endpoints require a bearer token / X-IVPC-Token.
- Web bind address and port are configurable.
- Audit log records IVPC administrative actions.
- SHA-256 baseline checks detect subsequent changes while the server is running.
- The core plugin is protected from disable via the web endpoint.
- Disable requests are rejected when enabled hard dependents exist.
- HTTP is not HTTPS; use a reverse proxy or private network.
