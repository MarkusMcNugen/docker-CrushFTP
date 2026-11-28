---
title: Security Model
weight: 2
---

## No default password

A new volume's first administrator gets a random password of 24 letters and digits, in `admin-password.txt`, readable by root only; the log never shows it. `crushadmin`, `password` and `NOT DISPLAYED!` are refused wherever a password is given. The old image set the administrator's password at every restart to one of those, so anyone who knew it could sign in; a volume it made gets a random password once. The password reaches CrushFTP on standard input inside the helper's Java process, never on a command line.

## Least privilege

The start runs as root only to give the volume to `PUID:PGID` and to write the root-only password file, and follows no link the volume holds while doing so. Downloads, checks and installs run as `PUID:PGID` with no capabilities, and so does the server, which keeps only `CAP_NET_BIND_SERVICE` for ports 21 and 443. [compose.yaml](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/compose.yaml) drops every other capability and sets `no-new-privileges` ([How To Harden The Container](../../how-to/harden-the-container/)).

## Checked downloads

The image holds no CrushFTP, so what a start installs comes from crushftp.com, over HTTPS only, and is checked before anything is installed: every entry's CRC-32 and size, names that cannot leave the CrushFTP folder, the version asked for, and a build newer than the installed one ([Versions And Updates](../../reference/versions-and-updates/#the-checks-on-every-download)). CrushFTP 10 and 11 downloads carry no signature, so for them the checks prove the zip is whole and safe to unpack, not who made it.

## Signed releases

CrushMFT 27 releases are signed. Each zip's `release.txt` lists every file with its size and SHA-256, and ends with a signature by a release key; the release key is signed by one of the vendor's two Ed25519 root keys, which the image carries. A start checks that chain, then every file against the list, and refuses the download if anything does not match: a file changed after signing, a changed `release.txt`, or a root the image does not know. CrushMFT's own launcher checks the same at every start.

## Java

The image runs Temurin's Java 25, the long-term-support release, at its newest update, which has the fix for Java4Shell (CVE-2026-114938). The server also starts with `-XX:-UseBASE64Intrinsics`, as the vendor's own start scripts do, which turns off the code path that attack uses.

## Scanned images

Every release is scanned with Trivy and fails on a critical vulnerability that already has a fix. The scan covers the Alpine packages and the jars in the image, the BouncyCastle and Derby ones for CrushFTP 10 among them. The image is rebuilt every week, so its packages and Java follow the fixes.

## What the image leaves to CrushFTP

The image does not change CrushFTP's own code, settings or users beyond the administrator it makes once. Keeping CrushFTP's settings safe, its protocols, users and the exposure of its admin pages, is the admin's work in CrushFTP. CrushFTP 10 gets no fixes from its vendor at all; beyond its BouncyCastle and Derby jars, its own code and the jQuery UI in its web interface stay as they are ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)).
