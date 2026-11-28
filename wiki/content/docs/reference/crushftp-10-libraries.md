---
title: CrushFTP 10's Libraries
weight: 6
---

CrushFTP 10 is end of life, and its zip ships BouncyCastle 1.80 and Derby 10.12.1.1, which have known vulnerabilities, critical ones among them: CVE-2025-14813 and CVE-2026-8763 in BouncyCastle, CVE-2022-46337 in Derby. The image carries fixed releases and puts them in `plugins/lib` at every CrushFTP 10 start.

| Jar in plugins/lib | Shipped by CrushFTP 10 | Put in place by the image |
|---|---|---|
| `bcprov-jdk18on.jar` | BouncyCastle 1.80 | BouncyCastle 1.87 |
| `bcpkix-jdk18on.jar` | BouncyCastle 1.80 | BouncyCastle 1.87 |
| `derby.jar` | Derby 10.12.1.1 | Derby 10.17.1.0 |
| `derbyshared.jar` | | Derby 10.17.1.0 |
| `derbytools.jar` | | Derby 10.17.1.0 |

The jars are their publishers' releases from Maven Central, each checked against a SHA-256 pinned in the image's build. BouncyCastle 1.87 is the release CrushFTP 11 ships. Derby 10.17.1.0 is the only Derby release Apache published with the fix for CVE-2022-46337; Derby 10.17 needs Java 21 or later, and the image runs Java 25.

A start replaces a jar only when its bytes differ, and never puts one in place of a jar with a newer version. An update that brings the old jars back gets them replaced at the same start, and the log names what changed:

```text
crushftp-image: 10.8.5_16: plugins/lib now holds bcpkix-jdk18on 1.87, bcprov-jdk18on 1.87, derby 10.17.1.0, derbyshared 10.17.1.0, derbytools 10.17.1.0 from the image
```

The jars are in the image, so the image scan of every release covers them. There is no setting to keep the shipped jars.

## The databases

Derby keeps CrushFTP 10's statistics and sync databases in `statsDB/` and `syncsDB/`. Derby 10.17 opens a database an older Derby made without changing its format, so the shipped Derby could open it again. A database Derby 10.17 makes itself, on a new CrushFTP 10 volume, is in 10.17's format, which an older Derby cannot open.

CrushFTP 11 ships Derby 10.14.2.1. A volume that ran CrushFTP 10 under this image therefore keeps Derby 10.17.1.0 after `CRUSHFTP_UPGRADE=11`: `.image/derby` records it, and the 11 start puts the Derby jars in place in the same way. CrushMFT 27 uses no Derby.

## The BouncyCastle resource

CrushFTP 10.8.5's code asks for BouncyCastle as a class path resource named `bcprov-jdk18on-1.80.jar`, which its zip does not hold. A fresh 10.8.5 install then logs `BCProxy:Failed to find /bcprov-jdk18on-1.80.jar`, and its SFTP server offers no host key. The image adds `plugins/lib/bcprov-jdk18on-1.80-resource.jar`, which holds `plugins/lib/bcprov-jdk18on.jar` under that name, so SFTP and PGP work, and rewrites it whenever that jar changes.

## What stays

CrushFTP 10's own code stays as it is, and so does the jQuery UI 1.12.1 in its web interface, which has four medium-severity findings. `CRUSHFTP_UPGRADE=11` or `27` moves a volume to a version the vendor still fixes ([How To Move To A Newer Version](../../how-to/move-to-a-newer-version/)).
