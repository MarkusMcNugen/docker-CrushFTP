---
title: CrushFTP 10's Libraries
weight: 6
---

CrushFTP 10 is end of life, and its zip includes BouncyCastle 1.80 and Derby 10.12.1.1, which have known vulnerabilities, some of them critical: CVE-2025-14813 and CVE-2026-8763 in BouncyCastle, CVE-2022-46337 in Derby. The image contains fixed releases and copies them into `plugins/lib` at every CrushFTP 10 start.

| Jar in plugins/lib | Included with CrushFTP 10 | Installed by the image |
|---|---|---|
| `bcprov-jdk18on.jar` | BouncyCastle 1.80 | BouncyCastle 1.87 |
| `bcpkix-jdk18on.jar` | BouncyCastle 1.80 | BouncyCastle 1.87 |
| `derby.jar` | Derby 10.12.1.1 | Derby 10.17.1.0 |
| `derbyshared.jar` | None | Derby 10.17.1.0 |
| `derbytools.jar` | None | Derby 10.17.1.0 |

The jars are their publishers' releases from Maven Central, each checked against a SHA-256 pinned in the image's build. BouncyCastle 1.87 is the release included with CrushFTP 11. Derby 10.17.1.0 is the only Derby release Apache published with the fix for CVE-2022-46337; Derby 10.17 needs Java 21 or later, and the image runs Java 25.

A start replaces a jar only when its contents differ, and never replaces a jar that has a newer version. If an update brings back the old jars, they are replaced at the same start, and the log lists what changed:

```text
crushftp-image: 10.8.5_16: plugins/lib now holds bcpkix-jdk18on 1.87, bcprov-jdk18on 1.87, derby 10.17.1.0, derbyshared 10.17.1.0, derbytools 10.17.1.0 from the image
```

The jars are in the image, so the scan of every release covers them. There is no setting to use CrushFTP 10's own jars instead.

## The databases

CrushFTP 10's statistics and sync databases are Derby databases in `statsDB/` and `syncsDB/`. Derby 10.17 opens a database made by an older Derby without changing its format, so CrushFTP 10's own Derby could still open it. A database that Derby 10.17 creates, on a new CrushFTP 10 volume, is in 10.17's format, which an older Derby cannot open.

CrushFTP 11 includes Derby 10.14.2.1. A volume that ran CrushFTP 10 under this image therefore still uses Derby 10.17.1.0 after `CRUSHFTP_UPGRADE=11`: `.image/derby` records this, and each CrushFTP 11 start copies the Derby jars into `plugins/lib` in the same way. CrushMFT 27 does not use Derby.

## The BouncyCastle resource

CrushFTP 10.8.5's code loads BouncyCastle as a class path resource named `bcprov-jdk18on-1.80.jar`, which its zip does not include. A new 10.8.5 install then logs `BCProxy:Failed to find /bcprov-jdk18on-1.80.jar`, and its SFTP server has no host key. The image adds `plugins/lib/bcprov-jdk18on-1.80-resource.jar`, which contains `plugins/lib/bcprov-jdk18on.jar` under that name, so SFTP and PGP work, and writes it again whenever that jar changes.

## What is not changed

CrushFTP 10's own code is not changed, and neither is the jQuery UI 1.12.1 in its web interface, which has four medium-severity findings. `CRUSHFTP_UPGRADE=11` or `27` upgrades a volume to a version the vendor still fixes ([How To Move To A Newer Version](../../how-to/move-to-a-newer-version/)).
