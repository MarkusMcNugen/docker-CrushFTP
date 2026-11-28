---
title: How To Fix A Failure
weight: 10
---

Every line the start writes begins with `crushftp-image:`; an error that stops the container says `error:`, and a warning `warning:`. Read them with `docker logs crushftp`. [Log Messages](../../reference/log-messages/) lists every line.

## The container stops at start

### A setting it does not accept

```text
crushftp-image: error: CRUSHFTP_VERSION must be 10, 11 or 27, not 12
```

The start checks every setting first and names the one it refuses: `CRUSHFTP_VERSION`, `CRUSHFTP_UPGRADE`, `CRUSHFTP_UPDATES`, `PUID`, `PGID`, `CRUSH_ADMIN_USER`, `CRUSHFTP_MEMORY`, or both password variables at once. Fix the variable ([Environment Variables](../../reference/environment-variables/)) and start again; nothing was changed.

### Volumes are mapped onto /config

```text
crushftp-image: error: 2 volumes are mapped onto /config (...)
```

Two of `/config`, `/var/opt/CrushFTP10`, `/var/opt/CrushFTP11`, `/var/opt/CrushMFT27`, `/app/CrushFTP11` and `/app/CrushMFT27` are mapped at once. They all lead to the same folder, so one would hide the other. Remove all but one mapping.

### The folder cannot be written

```text
crushftp-image: error: /config cannot be written by 99:100; give the folder to that user, or set PUID and PGID to its owner
```

The start gives `/config` to `PUID:PGID` when it belongs to someone else, but some storage, such as a network share mapped without permission to change owners, refuses. Give the folder to that user on the host, or set `PUID` and `PGID` to the folder's owner.

### Nothing to run

```text
crushftp-image: error: CrushMFT 27 could not be downloaded, and this volume has nothing to run
```

An empty volume needs its first download. The warning before it says why: crushftp.com could not be reached, stalled for 60 s, or the download was refused by its checks. Check the host's internet access and DNS, then start again.

```text
crushftp-image: error: /config holds settings or users but no CrushFTP or CrushMFT program; restore the program files, or set CRUSHFTP_UPGRADE to install one beside them
```

The program files are gone but the settings are there, as after copying only part of a folder. Restore the program files, or set `CRUSHFTP_UPGRADE` to `11` or `27` to install that version beside the settings.

### A password file that is not there

```text
crushftp-image: error: CRUSH_ADMIN_PASSWORD_FILE names /run/secrets/crushftp_admin, which cannot be read
```

The secret is not mounted, or is empty. Fix the secret, or unset the variable for a random password ([How To Set The Administrator](../set-the-administrator/)).

### CrushFTP 10's libraries

```text
crushftp-image: error: the image's BouncyCastle and Derby jars could not be put into /config/plugins/lib, so CrushFTP 10 is not started without them
```

The line before it gives the reason, such as a full disk or a `plugins/lib` that is not a plain folder. The server does not start with the vulnerable jars CrushFTP 10 ships ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)).

## It starts, with a warning

| Warning | Meaning |
|---|---|
| `no host folder or named volume is mapped to /config` | everything lives in an anonymous volume, lost with the container; map a folder |
| `... holds a password everyone knows` | `crushadmin`, `password` or `NOT DISPLAYED!` was refused; the administrator got a random password |
| `crushftp.com cannot be reached; ... starts as it is` | no update this start; the installed build runs |
| `the download was refused for the reason above` | a download failed its checks; nothing from it was installed |
| `CrushFTP 10 is end of life` | at every CrushFTP 10 start; move on with `CRUSHFTP_UPGRADE` |
| `the container gives no CAP_NET_BIND_SERVICE` | ports 21 and 443 open only where the system allows it ([How To Harden The Container](../harden-the-container/)) |
| `PUID=0 runs the server as root` | the server is not dropped to an unprivileged user |
| `FIPS mode could not start (exit code 78)` | CrushMFT's FIPS mode failed and the container stopped; fix what CrushMFT's log names before starting it again |

## The server is unhealthy

Every 30 s the health check asks port 8080 inside the container for CrushMFT 27's readiness address, `/WebInterface/api/readyz`, or the sign-in page of CrushFTP 10 and 11. Failures in the first five minutes after a start do not count, and three in a row after that make the container unhealthy. If the HTTP port was changed in the admin pages, set `CRUSH_ADMIN_PORT`, and `CRUSH_ADMIN_PROTOCOL=https` for an HTTPS port.
