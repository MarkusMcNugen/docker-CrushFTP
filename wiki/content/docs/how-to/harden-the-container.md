---
title: How To Harden The Container
weight: 6
---

The repository's [compose.yaml](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/compose.yaml) runs the image with every hardening option it supports. The tests start it with the same options.

## Only the capabilities the start script needs

```yaml
    cap_drop:
      - ALL
    cap_add:
      - CHOWN
      - DAC_OVERRIDE
      - KILL
      - SETGID
      - SETPCAP
      - SETUID
      - NET_BIND_SERVICE
    security_opt:
      - no-new-privileges:true
```

The start script runs as root only long enough to prepare the volume and switch to `PUID:PGID`. Each capability is needed for one of those steps:

| Capability | Used for |
|---|---|
| `CHOWN` | Making `PUID:PGID` the owner of the volume the first time. |
| `DAC_OVERRIDE` | Reading and writing the volume while another user owns it. |
| `SETUID`, `SETGID`, `SETPCAP` | Switching to `PUID:PGID` with every other capability removed. |
| `KILL` | Passing a stop signal to the server, which runs as another user. |
| `NET_BIND_SERVICE` | Opening ports 21 and 443. It is the only capability the server has. |

`no-new-privileges` stops any program in the container from gaining privileges through a setuid file. Downloads, checks and installs run as `PUID:PGID` with no capabilities at all ([Security Model](../../explanation/security-model/)).

If the container does not have `NET_BIND_SERVICE`, the start script prints a warning, and the server can open ports below 1024 only if the host allows it.

## Your own user and group

`PUID` and `PGID` set the user and group the server runs as, 99 and 100 by default, Unraid's `nobody:users`. Set them to the owner of the folders the server writes to:

```yaml
    environment:
      PUID: "1000"
      PGID: "1000"
```

The first start, and any start that finds `/config` owned by another user, makes that user the owner of `/config`. `PUID=0` runs the server as root, and the start script prints a warning.

## Stop gracefully

`stop_grace_period: 2m` (on Unraid, `--stop-timeout=120`) gives CrushFTP two minutes to finish transfers and save its state. tini is process 1 and passes the stop signal on to the server.

## Ports

Publish only the ports you use ([Ports](../../reference/ports/)). The admin pages are available on every HTTP and HTTPS port CrushFTP uses; do not expose them to the internet, or put them behind a reverse proxy or VPN.
