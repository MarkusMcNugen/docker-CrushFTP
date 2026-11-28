---
title: Ports
weight: 3
---

The image exposes the ports CrushFTP serves by default:

| Port | Serves |
|---|---|
| 21 | FTP and explicit FTPS |
| 443 | HTTPS: the web interface and the admin pages |
| 2000-2100 | FTP's passive data connections |
| 2222 | SFTP |
| 8080 | HTTP: the web interface and the admin pages; the health check asks here |
| 9090 | a second HTTP port |

Publish the ones you use. Each port is set in CrushFTP's admin pages and kept in `prefs.XML`: change a port there, then publish the new one, and for the HTTP port set `CRUSH_ADMIN_PORT` so the health check follows it.

The server runs as an unprivileged user and keeps one capability, `CAP_NET_BIND_SERVICE`, so it can open ports 21 and 443. FTP's passive range must be published whole, and in CrushFTP's settings the passive address must be the one clients reach, not the container's.
