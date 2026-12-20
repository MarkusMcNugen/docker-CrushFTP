---
title: Ports
weight: 3
---

The image exposes the ports CrushFTP uses by default:

| Port | Service |
|---|---|
| 21 | FTP and explicit FTPS. |
| 443 | HTTPS: the web interface and the admin pages. |
| 2000-2100 | FTP's passive data connections. |
| 2222 | SFTP |
| 8080 | HTTP: the web interface and the admin pages. The health check uses this port. |
| 9090 | A second HTTP port. |

Publish the ones you use. Each port is set in CrushFTP's admin pages and saved in `prefs.XML`. To change a port, change it there, publish the new port, and for the HTTP port set `CRUSH_ADMIN_PORT` so the health check uses the new port.

The server runs as an unprivileged user with one capability, `CAP_NET_BIND_SERVICE`, so it can open ports 21 and 443. Publish FTP's whole passive range, and in CrushFTP's settings set the passive address to the address clients connect to, not the container's.
