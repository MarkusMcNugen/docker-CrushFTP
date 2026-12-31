---
title: Log Messages
weight: 4
---

Every line the start script writes, in the order it writes them. Each line begins with `crushftp-image:`; a warning adds `warning:`, and an error, which stops the container, adds `error:`. The server's own log comes after these lines. Values in angle brackets vary. What to do about an error is in [How To Fix A Failure](../../how-to/fix-a-failure/).

## The image

| Message | Meaning |
|---|---|
| `a newer image, <version>, is available: run docker pull markusmcnugen/crushftp:latest, then create the container again` | Docker Hub has a newer version of the image. `IMAGE_UPDATE_CHECK=off` turns this check off. |
| `warning: IMAGE_BANNER must be auto, truecolor, 256, 16, plain or off, not <value>` | The banner is printed without colors. |

## Settings

| Message | Meaning |
|---|---|
| `error: CRUSHFTP_VERSION must be 27, 11 or 10, not <value>` | The version is not one the image installs. |
| `error: CRUSHFTP_UPGRADE must be 27 or 11, not <value>` | The upgrade target is not one the image supports. |
| `error: CRUSHFTP_UPDATES must be on or off, not <value>` | The value is not one of `on`, `off`, `true`, `false`, `yes`, `no`, `1` or `0`. |
| `error: PUID must be a number, not <value>`, and the same for `PGID` | The value is not a whole number. |
| `error: CRUSH_ADMIN_USER must start with a letter or a digit`, `error: CRUSH_ADMIN_USER may contain only letters, digits and . _ @ -` | The user name has a character that is not allowed. |
| `error: set CRUSH_ADMIN_PASSWORD or CRUSH_ADMIN_PASSWORD_FILE, not both` | Both password variables are set. |
| `error: CRUSHFTP_MEMORY must be a size such as 2g or 1536m, not <value>` | The size is not a whole number with `k`, `m` or `g`. |

## The volume

| Message | Meaning |
|---|---|
| `error: <n> folders or volumes are mapped to /config (<paths>). ...` | More than one of `/config` and the paths that link to it are mapped. |
| `warning: no host folder or named volume is mapped to /config, ...` | Docker made an unnamed volume, which is deleted with the container. |
| `changing the owner of <n> files and folders in /config to <uid>:<gid>` | Another user owned them. Root's password file and the image's records stay owned by root. |
| `error: the user <uid>:<gid> cannot write to /config; ...` | The storage does not allow the change of owner. |
| `error: the program in /config could not be read` | The image cannot read a build from the installed jar. |

## The program

| Message | Meaning |
|---|---|
| `the volume is empty: installing the newest build of <version>` | A new volume. |
| `the volume is empty: installing CrushFTP 10 <build> from your own copy, /config/CrushFTP10.zip` | A new CrushFTP 10 volume. |
| `error: CrushFTP 10 can be installed only from your own copy of CrushFTP10.zip, ...` | `CRUSHFTP_VERSION` is `10`, and the empty volume has no `CrushFTP10.zip`. |
| `error: /config/CrushFTP10.zip did not pass its checks, for the reason above; nothing from it was installed` | The line before it shows the failed check. |
| `/config contains <version> <build>` | An installed volume. |
| `CRUSHFTP_VERSION=<n> is ignored, because it applies only to an empty volume; this volume stays on <version>` | A version is already installed. |
| `CRUSHFTP_UPDATES=off: <version> <build> starts without a check for a newer build` | Updates are turned off. |
| `<build> is available (<build> is installed)` | The vendor's page shows a newer build. |
| `<build> is the newest build` | Nothing to download. |
| `warning: the vendor's build page could not be read; ...`, `warning: the build number on the vendor's page could not be read; ...` | The zip is downloaded and its build compared with the installed build. |
| `warning: https://www.crushftp.com could not be opened; <version> <build> starts without an update` | No update at this start. |
| `downloading <url>` | A download started. |
| `the download contains <version> <build> and passed its checks` | Every check passed. |
| `warning: the download did not pass its checks, for the reason above; nothing from it was installed` | The line before it shows the failed check. |
| `the download contains <build>, which is not newer than <build>; nothing was installed` | The build page could not be read, and the downloaded build is not newer. |
| `<build>: <n> files installed, 0 not changed; no backup, nothing was replaced` | CrushFTP 10 or 11 was installed on a new volume. |
| `<build>: <n> files installed, <n> not changed; the <n> replaced files are in backup/image/<zip>` | A CrushFTP 11 update. The end of the line shows the number of older backups deleted beyond the 3 newest. |
| `<build>: <n> files installed at the top of the volume` | CrushMFT 27 was installed on a new volume or after an upgrade. |
| `<build> is prepared; CrushMFT's launcher checks it and installs it as it starts` | A CrushMFT 27 update. |
| `warning: no update was installed; <version> <build> starts` | The download failed. |
| `warning: the update could not be installed, for the reason above; nothing was changed, and the installed build starts` | The line before it shows the folder or file that caused the failure. |
| `warning: the update could not be prepared, for the reason above; the installed build starts` | A CrushMFT 27 update could not be prepared. |
| `error: <version> could not be installed ...`, `error: <version> could not be prepared ...` | The install failed on a new volume or during an upgrade. |
| `error: <version> could not be downloaded, and this volume has no program to start` | The volume has no program, and the download failed. |
| `error: /config contains settings or users but no CrushFTP or CrushMFT program; ...` | The program files are missing. Restore them, or set `CRUSHFTP_UPGRADE`. |
| `CRUSHFTP_UPGRADE=<n>: /config contains settings or users but no program; installing <version>` | The program files were missing, and the version set in `CRUSHFTP_UPGRADE` is installed. |

## An upgrade to a newer version

| Message | Meaning |
|---|---|
| `CRUSHFTP_UPGRADE=<n>: upgrading this volume from <version> to <version>` | An upgrade started. |
| `warning: <version> could not be downloaded; nothing was changed, and <version> starts` | The upgrade's download failed, and the old version starts. |
| `<build>: <n> program entries moved to backup/image/<folder>` | The old program files were moved into `backup/image/`. |
| `<version> needs its own license: enter it in the admin pages after you sign in` | The license of the old version does not work in the new one. |
| `database drivers you added to plugins/lib and custom logos in WebInterface/ are now in backup/image/ with the earlier program files; copy back what you need` | Files you added to the old program folders are in `backup/image/`. |
| `CRUSHFTP_UPGRADE=<n> is not newer than the installed <version>; nothing to upgrade` | The variable is set, but the volume already runs that version or a newer one. |
| `finishing the upgrade to <version> that an earlier start began` | An upgrade that stopped halfway is being finished. |
| `error: <version> could not be downloaded to finish the upgrade; ...` | The download for an unfinished upgrade failed. |

## The administrator

| Message | Meaning |
|---|---|
| `the administrator <name>: the first administrator of a new volume. The password is in <where>. ...` | The first administrator of a new volume was created. |
| `the administrator <name>: the old image set this administrator's password at every start, so this start sets a new one, once. ...` | A volume made by the old image. |
| `warning: <variable> contains a default password that is public, and this image does not use it; ...` | `crushadmin`, `password` or `NOT DISPLAYED!` was set and is not used. |
| `error: CRUSH_ADMIN_PASSWORD_FILE is set to <path>, and that file cannot be read`, `... and that file is empty` | The password file is missing, cannot be read, or is empty. |
| `error: no random password could be made`, `error: the administrator <name> could not be saved` | The administrator could not be created. |

## CrushFTP 10

| Message | Meaning |
|---|---|
| `warning: CrushFTP 10 is at its end of life: its vendor no longer fixes it and has removed the download, ...` | Printed at every CrushFTP 10 start. |
| `warning: attackers have taken over servers through a flaw in CrushFTP <build> (CVE-2025-54309), which 10.8.5 fixed. ...` | The installed CrushFTP 10 is older than 10.8.5. |
| `<build>: plugins/lib now contains <jar> <version>, ... from the image` | The image's jars were copied into `plugins/lib`, on 10 or on an 11 that ran 10. |
| `<build> needs bcprov-jdk18on-1.80.jar, which its zip does not include: plugins/lib/bcprov-jdk18on-1.80-resource.jar now provides it ...` | The BouncyCastle resource that CrushFTP 10.8.5 loads was added. |
| `error: the image's BouncyCastle and Derby jars could not be copied into /config/plugins/lib, ...` | The jars could not be copied, so CrushFTP does not start. |

## The server

| Message | Meaning |
|---|---|
| `warning: CrushFTP needs 16000 open files, and this container allows <n>` | The container's open-file limit is too low. |
| `warning: PUID=0 runs the server as root` | The server runs as root. |
| `warning: the container does not have CAP_NET_BIND_SERVICE, so ports below 1024 open only where the system allows it` | Ports below 1024 open only if the host allows it. |
| `a restart was requested in the admin pages (exit code 64); starting again` | The server starts again. |
| `warning: FIPS mode could not start (exit code 78); fix the problem in CrushMFT's own message before you start it again` | CrushMFT's FIPS mode failed, and the container stopped. |
