---
title: How The Container Works
weight: 1
---

The image is the Temurin 25 Java runtime on Alpine, with tini, the start script, a small Java helper and the BouncyCastle and Derby jars for CrushFTP 10. CrushFTP itself lives in the volume. tini is process 1 and runs the start script, which prepares the volume as root and then runs the server as an unprivileged user.

## A start, step by step

1. **Settings.** Every variable is checked; one the image does not accept stops the container before anything changes.
2. **The volume.** The start reads the container's mounts: more than one mapping onto `/config` is refused, and no mapping at all is warned about. A volume owned by someone else is given to `PUID:PGID`, without following any link inside it, except `admin-password.txt`, which stays root's.
3. **The program.** The helper reads the installed build from inside the jar: its `ServerStatus` class carries the version and the build number. Then one of:
   - an installed volume is updated within its version ([Versions And Updates](../../reference/versions-and-updates/)), or moved to a newer one when `CRUSHFTP_UPGRADE` asks;
   - a move that stopped halfway is finished;
   - a CrushMFT 27 version staged on an otherwise empty volume is placed;
   - an empty volume gets the version `CRUSHFTP_VERSION` names;
   - settings without a program stop the container rather than install over them.
4. **The administrator.** On a new volume, or once on a volume the old image made, the helper writes the administrator with CrushFTP's own `-A`, run inside the helper's Java process so that the password, read from standard input, is on no command line ([How To Set The Administrator](../../how-to/set-the-administrator/)).
5. **CrushFTP 10's libraries.** On CrushFTP 10, and on an 11 that ran 10, the fixed BouncyCastle and Derby jars are put in place ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)).
6. **The server.** The open-file limit is raised to the 16000 CrushFTP asks for, and the server starts as `PUID:PGID` with only `CAP_NET_BIND_SERVICE`: CrushFTP 10 and 11 through their `CrushFTPJarProxy.jar`, CrushMFT 27 through a copy of its `CrushLauncher.jar`, told that it runs in a container so that it leaves Java to the image.

Downloads, checks and installs run as `PUID:PGID` with no capabilities. Root is needed only to give the volume away in step 2, to write the root-only password file and the image's own records in `.image/`, and to drop to `PUID:PGID` in step 6.

## While it runs

The start script waits on the server and passes on `docker stop`'s signal, so CrushFTP finishes its shutdown. An exit code of 64, a restart asked for in the admin pages, starts the server again in place; 78, a FIPS mode failure, is not retried. Any other exit ends the container with the server's code.

The health check asks the HTTP port inside the container every 30 s: CrushMFT 27's readiness address, or the sign-in page of CrushFTP 10 and 11.

## The helper

The helper is one Java class, compiled when the image is built, that does everything the start script would otherwise do with tools the image does not carry: reading builds from class files, checking zips entry by entry, verifying CrushMFT's Ed25519 signatures, installing and staging, setting old program files aside, making the administrator, and putting CrushFTP 10's libraries in place. It refuses with a reason on standard error rather than guessing.
