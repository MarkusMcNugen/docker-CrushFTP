---
title: How To Harden The Container
weight: 6
---

The repository's [compose.yaml](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/compose.yaml) runs the image with every hardening option it supports. The tests start it with the same options.

## Only the capabilities the start needs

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

The start runs as root only long enough to prepare the volume and drop to `PUID:PGID`, and each capability is one of those steps:

| Capability | Used for |
|---|---|
| `CHOWN` | giving the volume to `PUID:PGID` the first time |
| `DAC_OVERRIDE` | reading and writing the volume while another user owns it |
| `SETUID`, `SETGID`, `SETPCAP` | dropping to `PUID:PGID` with every other capability removed |
| `KILL` | passing a stop signal to the server, which runs as another user |
| `NET_BIND_SERVICE` | the one the server keeps, for ports 21 and 443 |

`no-new-privileges` stops any program in the container from gaining privileges through a setuid file. Downloads, checks and installs run as `PUID:PGID` with no capabilities at all ([Security Model](../../explanation/security-model/)).

Without `NET_BIND_SERVICE` in the container, the start warns and the server opens ports below 1024 only where the system allows it.

## Your own user and group

`PUID` and `PGID` choose the user and group the server runs as, 99 and 100 by default, Unraid's `nobody:users`. Set them to the owner of the folders the server writes to:

```yaml
    environment:
      PUID: "1000"
      PGID: "1000"
```

The first start, and any start that finds `/config` owned by someone else, gives `/config` to that user. `PUID=0` runs the server as root, and the start warns.

## Stop gracefully

`stop_grace_period: 2m` (on Unraid, `--stop-timeout=120`) gives CrushFTP two minutes to finish transfers and save its state. tini is process 1 and passes the stop signal on to the server.

## Ports

Publish only the ports you use ([Ports](../../reference/ports/)). The admin pages are on every HTTP and HTTPS port CrushFTP serves; keep them off the internet, or behind a reverse proxy or VPN.
