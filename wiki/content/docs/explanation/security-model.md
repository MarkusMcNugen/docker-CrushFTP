---
title: Security Model
weight: 2
---

## No default password

A new volume's first administrator gets a random password of 24 letters and digits, in `admin-password.txt`, readable by root only; the log never shows it. `crushadmin`, `password` and `NOT DISPLAYED!` are never used, wherever a password is set. The old image set the administrator's password to one of those at every restart, so anyone who knew it could sign in; a volume made by the old image gets a random password once. The password is passed to CrushFTP on standard input inside the helper's Java process, never on a command line.

## Least privilege

The start script runs as root only to make `PUID:PGID` the owner of the volume and to write the password file only root can read, and it follows no link inside the volume while doing so. Downloads, checks and installs run as `PUID:PGID` with no capabilities. The server also runs as `PUID:PGID`, with only `CAP_NET_BIND_SERVICE`, for ports 21 and 443. [compose.yaml](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/compose.yaml) drops every other capability and sets `no-new-privileges` ([How To Harden The Container](../../how-to/harden-the-container/)).

## Checked downloads

The image does not contain CrushFTP, so everything a start installs is downloaded from crushftp.com, over HTTPS only, and checked before anything is installed: the CRC-32 and size of every file in the zip, file names that cannot put a file outside the CrushFTP folder, the version that was set, and a build newer than the installed one ([Versions And Updates](../../reference/versions-and-updates/#the-checks-on-every-download)). CrushFTP 11's download is not signed, and neither is your own copy of CrushFTP 10's zip, so for them the checks prove that the zip is complete and safe to unpack, not who made it.

## Signed releases

CrushMFT 27 releases are signed. Each zip's `release.txt` lists every file with its size and SHA-256, and ends with a signature by a release key. The release key is signed by one of the vendor's two Ed25519 root keys, which are built into the image. At each start the container checks that chain, then every file against the list, and rejects the download if anything does not match: a file changed after signing, a changed `release.txt`, or a root key the image does not have. CrushMFT's own launcher makes the same checks at every start.

## Java

The image runs Temurin's Java 25, the long-term-support release, at its newest update, which has the fix for Java4Shell (CVE-2026-114938). The server also starts with `-XX:-UseBASE64Intrinsics`, as the vendor's own start scripts do, which turns off the code path that attack uses.

## Scanned images

Every release build scans the image with Trivy and stops on a critical vulnerability that has a fix. The scan covers the Alpine packages and the jars in the image, including the BouncyCastle and Derby jars for CrushFTP 10. The image is rebuilt every week, so its packages and Java get the newest fixes.

## What the image does not change

The image does not change CrushFTP's own code, settings or users, apart from the administrator it creates once. Securing CrushFTP's settings, protocols, users and admin pages is the administrator's job in CrushFTP. CrushFTP 10 gets no fixes from its vendor at all; apart from its BouncyCastle and Derby jars, its own code and the jQuery UI in its web interface are not changed ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)).
