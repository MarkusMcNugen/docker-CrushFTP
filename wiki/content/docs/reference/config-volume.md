---
title: The /config Volume
weight: 2
---

`/config` is the CrushFTP folder. It contains the program the image installed, everything CrushFTP saves, and a few of the image's own files. `/var/opt/CrushFTP10`, `/var/opt/CrushFTP11`, `/var/opt/CrushMFT27`, `/app/CrushFTP11` and `/app/CrushMFT27` are links to it, so a volume mapped at one of those paths works without changes. The image makes `PUID:PGID`, 99 and 100 by default, the owner of the folder.

## The program

| Path | Contents |
|---|---|
| `CrushMFT.jar`, `CrushLauncher.jar`, `release.txt` | CrushMFT 27: the server, the launcher that starts and updates it, and the signed list of every file in the version. |
| `CrushFTP.jar` | CrushFTP 10 or 11: the server. |
| `CrushFTP10.zip` | Your own copy of CrushFTP 10's zip, if you installed version 10 from it. The image does not change or delete it. |
| `plugins/`, `WebInterface/` | The plugins and their libraries, and the web interface. |

## What CrushFTP saves

| Path | Contents |
|---|---|
| `prefs.XML` | The server's settings. |
| `users/` | Users, groups and the administrators. |
| `jobs/` | Scheduled jobs. |
| `logs/`, `CrushFTP.log`, `CrushMFT.log` | The server's logs. |
| `ssh_host_*_key` | SFTP's host keys. |
| `statsDB/`, `syncsDB/` | The statistics and sync databases of CrushFTP 10 and 11, in Derby. |

## The image's own files

| Path | Contents |
|---|---|
| `admin-password.txt` | The administrator's random password, readable by root only, until you delete it. |
| `.image/admin` | The record that the administrator step is done; the step never runs again. |
| `.image/download/` | A download while it is checked; deleted once it is installed or rejected. |
| `.image/upgrade` | The version an upgrade is changing to, while the upgrade runs. |
| `.image/derby` | The record that the volume ran CrushFTP 10 with the image's Derby, so the volume still uses that Derby after an upgrade to 11. |
| `backup/image/<old>-before-<new>-<time>.zip` | The files a CrushFTP 11 update replaced, or a CrushFTP 10 update by an earlier version of the image. An update saves only the 3 newest zips. |
| `backup/image/CrushFTP<version>-<build>-program/` | The program files moved here by an upgrade to a newer version. |
| `backup/updates/v<build>/`, `backup/updates/next` | CrushMFT 27 builds prepared for its launcher, and the one it installs at its next start. |
| `backup/updates/bad` | Builds that CrushMFT's launcher marked as bad; the image never prepares them again. |
| `backup/_tmp/` | The copies of the jars CrushFTP runs from, made as it starts. |

## Backing it up

Stop the container and copy the whole folder: the program, settings, users, keys and databases are all in it. Back up the folders mapped for users' files as well; they are not in `/config`.
