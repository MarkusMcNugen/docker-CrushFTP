---
title: The /config Volume
weight: 2
---

`/config` is the CrushFTP folder. It holds the program the image installed, everything CrushFTP keeps, and a few files of the image's own. `/var/opt/CrushFTP10`, `/var/opt/CrushFTP11`, `/var/opt/CrushMFT27`, `/app/CrushFTP11` and `/app/CrushMFT27` are links to it, so a volume mapped at one of those paths is used where it is. The image gives it to `PUID:PGID`, 99 and 100 by default.

## The program

| Path | Holds |
|---|---|
| `CrushMFT.jar`, `CrushLauncher.jar`, `release.txt` | CrushMFT 27: the server, the launcher that starts and updates it, and the signed list of every file in the version |
| `CrushFTP.jar` | CrushFTP 10 or 11 |
| `plugins/`, `WebInterface/` | the plugins and their libraries, and the web interface |

## What CrushFTP keeps

| Path | Holds |
|---|---|
| `prefs.XML` | the server's settings |
| `users/` | users, groups and the administrators |
| `jobs/` | scheduled jobs |
| `logs/`, `CrushFTP.log`, `CrushMFT.log` | the server's logs |
| `ssh_host_*_key` | SFTP's host keys |
| `statsDB/`, `syncsDB/` | the statistics and sync databases of CrushFTP 10 and 11, in Derby |

## The image's own files

| Path | Holds |
|---|---|
| `admin-password.txt` | the administrator's random password, readable by root only, until you delete it |
| `.image/admin` | the record that the administrator step is done; it never runs again |
| `.image/download/` | a download while it is checked; removed once installed or refused |
| `.image/upgrade` | the version a move is going to, while the move runs |
| `.image/derby` | the record that the volume ran CrushFTP 10 with the image's Derby, which keeps that Derby after a move to 11 |
| `backup/image/<old>-before-<new>-<time>.zip` | the files a CrushFTP 10 or 11 update replaced; the newest 3 are kept |
| `backup/image/CrushFTP<version>-<build>-program/` | the program files a move to a newer version set aside |
| `backup/updates/v<build>/`, `backup/updates/next` | CrushMFT 27 builds staged for its launcher, and the one it puts at the top as it next starts |
| `backup/updates/bad` | builds CrushMFT's launcher marked bad; the image never stages them again |
| `backup/_tmp/` | the copies of the jars CrushFTP runs from, made as it starts |

## Backing it up

Stop the container and copy the whole folder: the program, settings, users, keys and databases are all in it. Back up the folders mapped for users' files as well; they are not in `/config`.
