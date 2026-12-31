---
title: How The Container Works
weight: 1
---

The image is the Temurin 25 Java runtime on Alpine, with tini, the start script, a small Java helper and the BouncyCastle and Derby jars for CrushFTP 10. CrushFTP itself is installed in the volume. tini is process 1 and runs the start script, which prepares the volume as root and then runs the server as an unprivileged user.

## A start, step by step

1. **Settings.** Every variable is checked; a value the image does not allow stops the container before anything changes.
2. **The volume.** The start script reads the container's mounts. It stops with an error if more than one folder or volume is mapped to `/config`, and prints a warning if none is. If another user owns the volume, the owner is changed to `PUID:PGID`, without following any link inside it; only `admin-password.txt` stays owned by root.
3. **The program.** The helper reads the installed build from inside the jar: its `ServerStatus` class contains the version and the build number. Then one of these happens:
   - An installed CrushMFT 27 or CrushFTP 11 is updated within its version ([Versions And Updates](../../reference/versions-and-updates/)). An installed CrushFTP 10 has no updates. Either is upgraded to a newer version when `CRUSHFTP_UPGRADE` is set.
   - An upgrade that stopped halfway is finished.
   - A CrushMFT 27 version already downloaded to an otherwise empty volume is installed.
   - An empty volume gets the version set in `CRUSHFTP_VERSION`. CrushMFT 27 and CrushFTP 11 are downloaded; CrushFTP 10 is installed from your own copy of its zip.
   - If the volume has settings but no program, the version set in `CRUSHFTP_UPGRADE` is installed next to them. Without that variable, the container stops.
4. **The administrator.** On a new volume, or once on a volume made by the old image, the helper creates the administrator with CrushFTP's own `-A` option. It runs inside the helper's Java process, so the password, read from standard input, is never on a command line ([How To Set The Administrator](../../how-to/set-the-administrator/)).
5. **CrushFTP 10's libraries.** On CrushFTP 10 the fixed BouncyCastle and Derby jars are copied into `plugins/lib`, and on an 11 that ran 10 before, the fixed Derby jars ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)).
6. **The server.** The open-file limit is raised to 16000, the number CrushFTP requests, and the server starts as `PUID:PGID` with only `CAP_NET_BIND_SERVICE`. CrushFTP 10 and 11 start through their `CrushFTPJarProxy.jar`, and CrushMFT 27 through a copy of its `CrushLauncher.jar`, with `-Dcrushmft.container=true` so that it does not update Java, which the image provides.

Downloads, checks and installs run as `PUID:PGID` with no capabilities. Root is needed only to change the volume's owner in step 2, to write the password file only root can read and the image's own records in `.image/`, and to switch to `PUID:PGID` in step 6.

## While it runs

The start script waits for the server and passes on the signal from `docker stop`, so CrushFTP can finish its shutdown. Exit code 64 means a restart was requested in the admin pages, and the server starts again in the same container. Exit code 78, a FIPS mode failure, is not retried. Any other exit code ends the container with the server's code.

Every 30 s the health check requests CrushMFT 27's readiness address, or the sign-in page of CrushFTP 10 and 11, on the HTTP port inside the container.

## The helper

The helper is one Java class, compiled when the image is built. It does the work that would otherwise need tools the image does not include: reading builds from class files, checking each file in a zip, verifying CrushMFT's Ed25519 signatures, installing CrushFTP and preparing CrushMFT updates, moving old program files into `backup/image/`, creating the administrator, and copying CrushFTP 10's libraries into `plugins/lib`. When a check fails, it stops and writes the reason on standard error instead of guessing.
