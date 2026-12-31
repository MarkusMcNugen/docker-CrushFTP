---
title: Environment Variables
weight: 1
---

Every variable the container reads. All are optional. If a value is not allowed, the container stops at start, before anything is changed, with an error that shows the variable.

| Variable | Default | Accepted values | Effect |
|---|---|---|---|
| `CRUSHFTP_VERSION` | `27` | `27`, `11`, `10` | The version installed on an empty volume. `10` needs your own copy of `CrushFTP10.zip` in the volume ([How To Choose A Version](../../how-to/choose-a-version/)). On an installed volume it is ignored, and the log shows the version the volume stays on. |
| `CRUSHFTP_UPGRADE` | Empty | `11`, `27` | Upgrades an installed volume to that newer major version ([How To Move To A Newer Version](../../how-to/move-to-a-newer-version/)). If the value is not newer than the installed version, the log shows it and nothing changes. |
| `CRUSHFTP_UPDATES` | `on` | `on`, `off`, `true`, `false`, `yes`, `no`, `1`, `0` | `off` runs the installed build at each start without checking for a newer one ([How To Update And Go Back](../../how-to/update-and-go-back/#stay-on-one-build)). A new volume still gets its first download, and `CRUSHFTP_UPGRADE` still upgrades a volume. |
| `CRUSH_ADMIN_USER` | `crushadmin` | Starts with a letter or a digit; letters, digits and `. _ @ -`. | The administrator the image creates or resets. |
| `CRUSH_ADMIN_PASSWORD` | Empty | Any text except `crushadmin`, `password` and `NOT DISPLAYED!`. | That administrator's password, instead of a random one in `admin-password.txt`. |
| `CRUSH_ADMIN_PASSWORD_FILE` | Empty | A path inside the container. | A file that contains that password, such as a Docker secret; a single newline at its end is removed. Cannot be set together with `CRUSH_ADMIN_PASSWORD`. |
| `CRUSHFTP_MEMORY` | Empty: half the container's memory | A whole number with `k`, `m` or `g`, such as `2g` or `1536m`. | The most memory Java's heap may use (`-Xmx`). When it is empty, the heap is set with `-XX:MaxRAMPercentage=50`. |
| `PUID` | `99` | A whole number. | The user the server runs as and that owns the volume. `0` runs the server as root, with a warning. |
| `PGID` | `100` | A whole number. | The group the server runs as and that owns the volume. |
| `CRUSH_ADMIN_PROTOCOL` | `http` | `http`, `https` | The protocol the health check uses. |
| `CRUSH_ADMIN_PORT` | `8080` | A port number. | The port inside the container that the health check connects to. |
| `IMAGE_BANNER` | `auto` | `auto`, `truecolor`, `256`, `16`, `plain`, `off` | The boot banner: the logo, the image's name and version, and its maintainer. `auto` picks the colors from `COLORTERM` and `TERM`, and uses 256 colors when neither shows how many colors the terminal has. |
| `IMAGE_UPDATE_CHECK` | `on` | `on`, `off` | At boot, checks Docker Hub, waiting up to 10 s, for a newer image of the same major version, and logs a line if there is one. `off` skips the check. |
| `NO_COLOR` | Empty | Any value. | When set, the start script's lines have no colors ([no-color.org](https://no-color.org)). |
| `TZ` | `UTC` | A time zone name, such as `Europe/Berlin`. | The time zone of CrushFTP's log. |

The administrator variables are used only when the image creates or resets an administrator: the first administrator on a new volume, or once on a volume made by the old image ([How To Set The Administrator](../../how-to/set-the-administrator/)). Changing them later has no effect.

CrushFTP's own settings, such as its ports, users and protocols, are set in its admin pages and saved in `/config`.
