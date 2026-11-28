---
title: Environment Variables
weight: 1
---

Every variable the container reads. All are optional. A value the image does not accept stops the container at start with a message naming the variable, before anything is changed.

| Variable | Default | Accepted values | Effect |
|---|---|---|---|
| `CRUSHFTP_VERSION` | `27` | `10`, `11`, `27` | The version an empty volume gets ([How To Choose A Version](../../how-to/choose-a-version/)). An installed volume keeps its own, and the log says so |
| `CRUSHFTP_UPGRADE` | empty | `11`, `27` | Moves an installed volume to that newer major version ([How To Move To A Newer Version](../../how-to/move-to-a-newer-version/)); a value not newer than the installed one is logged and changes nothing |
| `CRUSHFTP_UPDATES` | `on` | `on`, `off`, `true`, `false`, `yes`, `no`, `1`, `0` | `off` runs the installed build at each start without looking for a newer one ([How To Update And Go Back](../../how-to/update-and-go-back/#hold-a-build)); a new volume still gets its first download, and `CRUSHFTP_UPGRADE` still moves a volume |
| `CRUSH_ADMIN_USER` | `crushadmin` | starts with a letter or a digit; letters, digits and `. _ @ -` | The administrator the image makes or resets |
| `CRUSH_ADMIN_PASSWORD` | empty | any text but `crushadmin`, `password` and `NOT DISPLAYED!` | That administrator's password, instead of a random one in `admin-password.txt` |
| `CRUSH_ADMIN_PASSWORD_FILE` | empty | a path inside the container | A file holding that password, such as a Docker secret; one newline at its end is dropped. Not together with `CRUSH_ADMIN_PASSWORD` |
| `CRUSHFTP_MEMORY` | empty: half the container's memory | a whole number with `k`, `m` or `g`, such as `2g` or `1536m` | The most memory Java's heap may use (`-Xmx`); empty gives `-XX:MaxRAMPercentage=50` |
| `PUID` | `99` | a whole number | The user the server runs as and the volume belongs to; `0` runs it as root, with a warning |
| `PGID` | `100` | a whole number | The group the server runs as and the volume belongs to |
| `CRUSH_ADMIN_PROTOCOL` | `http` | `http`, `https` | The protocol the health check uses |
| `CRUSH_ADMIN_PORT` | `8080` | a port | The port the health check asks inside the container |
| `IMAGE_BANNER` | `auto` | `auto`, `truecolor`, `256`, `16`, `plain`, `off` | The boot banner: the logo, the image's name and version and its maintainer; `auto` picks the colors from `COLORTERM` and `TERM`, 256 colors when they say nothing |
| `IMAGE_UPDATE_CHECK` | `on` | `on`, `off` | At boot, asks Docker Hub, waiting up to 10 s, whether a newer image of the same major is out, and says so; `off` skips it |
| `NO_COLOR` | empty | anything | Set to anything, the start's lines carry no colors ([no-color.org](https://no-color.org)) |
| `TZ` | `UTC` | a zone name such as `Europe/Berlin` | The time zone of CrushFTP's log |

The administrator variables apply only when the image makes or resets an administrator: the first one on a new volume, or once on a volume the old image made ([How To Set The Administrator](../../how-to/set-the-administrator/)). Later changes to them change nothing.

Settings of CrushFTP itself, its ports, users, protocols and the like, are made in its admin pages and stored in `/config`.
