---
title: Log Messages
weight: 4
---

Every line the start script writes, in the order it writes them. Each line begins with `crushftp-image:`; a warning adds `warning:`, and an error, which stops the container, adds `error:`. The server's own log comes after these lines. Values in angle brackets vary. What to do about an error is in [How To Fix A Failure](../../how-to/fix-a-failure/).

## Settings

| Message | Meaning |
|---|---|
| `error: CRUSHFTP_VERSION must be 10, 11 or 27, not <value>` | The version is not one the image installs. |
| `error: CRUSHFTP_UPGRADE must be 11 or 27, not <value>` | The upgrade target is not one the image supports. |
| `error: CRUSHFTP_UPDATES must be on or off, not <value>` | The value is not one of `on`, `off`, `true`, `false`, `yes`, `no`, `1` or `0`. |
| `error: PUID must be a number, not <value>`, and the same for `PGID` | The value is not a whole number. |
| `error: CRUSH_ADMIN_USER must start with a letter or a digit`, `error: CRUSH_ADMIN_USER may hold only letters, digits and . _ @ -` | The user name has a character that is not allowed. |
| `error: set CRUSH_ADMIN_PASSWORD or CRUSH_ADMIN_PASSWORD_FILE, not both` | Both password variables are set. |
| `error: CRUSHFTP_MEMORY takes a size such as 2g or 1536m, not <value>` | The size is not a whole number with `k`, `m` or `g`. |

## The volume

| Message | Meaning |
|---|---|
| `error: <n> volumes are mapped onto /config (<paths>) ...` | More than one of `/config` and the paths that link to it are mapped. |
| `warning: no host folder or named volume is mapped to /config, ...` | The volume is anonymous and is deleted with the container. |
| `giving /config to <uid>:<gid>: <n> of its files and folders belonged to another user` | The owner of those files and folders is changed to `PUID:PGID`; root's password file and the image's records stay owned by root. |
| `error: /config cannot be written by <uid>:<gid>; ...` | The storage does not allow the change of owner. |
| `error: the program in /config cannot be read` | The image cannot read a build from the installed jar. |

## The program

| Message | Meaning |
|---|---|
| `an empty volume: installing <version>, its newest build` | A new volume. |
| `/config holds <version> <build>` | An installed volume. |
| `CRUSHFTP_VERSION=<n> only chooses what an empty volume gets; this one keeps <version>` | The variable is ignored for an installed volume. |
| `CRUSHFTP_UPDATES=off: <version> <build> starts as it is, without a look for a newer build` | Updates are turned off. |
| `<build> is out (<build> is installed)` | The vendor's page shows a newer build. |
| `<build> is the newest build` | Nothing to download. |
| `warning: the vendor's build page could not be read; the download itself decides`, `warning: the vendor's page names a build this image cannot read; ...` | The zip is downloaded and its build compared with the installed build. |
| `warning: https://www.crushftp.com cannot be reached; <version> <build> starts as it is` | No update at this start. |
| `downloading <url>` | A download started. |
| `the download holds <version> <build>, checked` | Every check passed. |
| `warning: the download was refused for the reason above; nothing from it is installed` | The line before it shows the failed check. |
| `the download holds <build>, which is not newer than <build>; nothing is installed` | CrushFTP 10, which has no build page: the downloaded build is not newer. |
| `<build>: <n> files placed, <n> kept as they were; the <n> replaced files are in backup/image/<zip>` | A CrushFTP 10 or 11 update. A count at the end of the line shows the older backups deleted beyond the 3 newest. |
| `<build>: <n> files placed at the top` | CrushMFT 27 was installed on a new volume or after an upgrade. |
| `<build> is staged; CrushLauncher checks it and puts it at the top as it starts` | A CrushMFT 27 update, which its launcher installs at its next start. |
| `warning: no update this time; <version> <build> starts as it is` | The download failed. |
| `warning: the update could not be installed, for the reason above; nothing was changed, and the installed build starts as it is` | The line before it shows the folder or file that caused the failure. |
| `warning: the update could not be staged, for the reason above; the installed build starts as it is` | A CrushMFT 27 update could not be prepared. |
| `error: <version> could not be installed in /config, for the reason above`, `error: <version> could not be staged ...`, `error: <version> could not be put at the top ...` | The install failed on a new volume or during an upgrade. |
| `error: <version> could not be downloaded, and this volume has nothing to run` | An empty volume, and the download failed. |
| `error: /config holds settings or users but no CrushFTP or CrushMFT program; ...` | The volume has settings or users but no program. |

## An upgrade to a newer version

| Message | Meaning |
|---|---|
| `CRUSHFTP_UPGRADE=<n>: moving this volume from <version> to <version>` | An upgrade started. |
| `warning: <version> could not be downloaded; nothing was changed, and <version> starts as it is` | The upgrade's download failed, and the old version starts. |
| `<build>: <n> program entries moved to backup/image/<folder>` | The old program files were moved into `backup/image/`. |
| `<version> needs a license of its own: enter it in the admin pages after signing in` | The new version needs its own license. |
| `database drivers added to plugins/lib and custom logos in WebInterface/ are in the set-aside program files under backup/image/; copy back what you need` | Files you added to the old program folders are in `backup/image/`. |
| `CRUSHFTP_UPGRADE=<n> is not newer than the installed <version>; nothing to move` | The variable is set, but the volume already runs that version or a newer one. |
| `finishing the move to <version> that an earlier start began` | An upgrade that stopped halfway is being finished. |
| `error: <version> could not be downloaded to finish the move; ...` | The download for an unfinished upgrade failed. |

## The administrator

| Message | Meaning |
|---|---|
| `the administrator <name>: the first administrator of a new volume. Its password is in <where>; ...` | The first administrator of a new volume was created. |
| `the administrator <name>: the old image set this administrator's password at every start; it gets its own once. ...` | A volume made by the old image; the administrator's password is reset once. |
| `warning: <variable> holds a password everyone knows, which this image does not use; ...` | `crushadmin`, `password` or `NOT DISPLAYED!` was set and is not used. |
| `error: CRUSH_ADMIN_PASSWORD_FILE names <path>, which cannot be read`, `error: CRUSH_ADMIN_PASSWORD_FILE names an empty file` | The password file is missing, cannot be read, or is empty. |
| `error: no random password could be made`, `error: the administrator <name> could not be written` | The administrator could not be created. |

## CrushFTP 10's libraries

| Message | Meaning |
|---|---|
| `warning: CrushFTP 10 is end of life and its vendor fixes nothing in it. ...` | Printed at every CrushFTP 10 start. |
| `<build>: plugins/lib now holds <jar> <version>, ... from the image` | The image's jars were copied into `plugins/lib`, on 10 or on an 11 that ran 10. |
| `<build> asks for bcprov-jdk18on-1.80.jar, which its zip lacks: plugins/lib/bcprov-jdk18on-1.80-resource.jar now provides it ...` | The BouncyCastle resource that CrushFTP 10.8.5 loads was added. |
| `error: the image's BouncyCastle and Derby jars could not be put into /config/plugins/lib, ...` | The jars could not be copied, so CrushFTP 10 does not start. |

## The server

| Message | Meaning |
|---|---|
| `warning: CrushFTP asks for 16000 open files and this container allows <n>` | The container's open-file limit is lower than CrushFTP requests. |
| `warning: PUID=0 runs the server as root` | The server runs as root. |
| `warning: the container gives no CAP_NET_BIND_SERVICE, so ports below 1024 open only where the system allows it` | Ports below 1024 open only if the host allows it. |
| `a restart was asked for (exit code 64); starting again` | A restart was requested in the admin pages. |
| `warning: FIPS mode could not start (exit code 78); fix what CrushMFT names before starting it again` | CrushMFT's FIPS mode failed, and the container stopped. |
