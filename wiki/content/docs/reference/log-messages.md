---
title: Log Messages
weight: 4
---

Every line the start writes, in the order a start writes them. Each begins with `crushftp-image:`; a warning adds `warning:`, and an error, which stops the container, `error:`. The server's own log follows. Values in angle brackets vary. What to do about an error is in [How To Fix A Failure](../../how-to/fix-a-failure/).

## Settings

| Message | Meaning |
|---|---|
| `error: CRUSHFTP_VERSION must be 10, 11 or 27, not <value>` | an unknown version |
| `error: CRUSHFTP_UPGRADE must be 11 or 27, not <value>` | an unknown move |
| `error: CRUSHFTP_UPDATES must be on or off, not <value>` | |
| `error: PUID must be a number, not <value>`, and the same for `PGID` | |
| `error: CRUSH_ADMIN_USER must start with a letter or a digit`, `error: CRUSH_ADMIN_USER may hold only letters, digits and . _ @ -` | |
| `error: set CRUSH_ADMIN_PASSWORD or CRUSH_ADMIN_PASSWORD_FILE, not both` | |
| `error: CRUSHFTP_MEMORY takes a size such as 2g or 1536m, not <value>` | |

## The volume

| Message | Meaning |
|---|---|
| `error: <n> volumes are mapped onto /config (<paths>) ...` | more than one of `/config` and the paths that lead to it are mapped |
| `warning: no host folder or named volume is mapped to /config, ...` | the volume is anonymous and goes with the container |
| `giving /config to <uid>:<gid>: <n> of its files and folders belonged to another user` | those entries are given to `PUID:PGID`; root's password file and records stay root's |
| `error: /config cannot be written by <uid>:<gid>; ...` | the storage refused the owner change |
| `error: the program in /config cannot be read` | the installed jar is not one the image can read a build from |

## The program

| Message | Meaning |
|---|---|
| `an empty volume: installing <version>, its newest build` | a new volume |
| `/config holds <version> <build>` | an installed volume |
| `CRUSHFTP_VERSION=<n> only chooses what an empty volume gets; this one keeps <version>` | the variable is ignored for an installed volume |
| `CRUSHFTP_UPDATES=off: <version> <build> starts as it is, without a look for a newer build` | updates are held |
| `<build> is out (<build> is installed)` | the vendor's page names a newer build |
| `<build> is the newest build` | nothing to download |
| `warning: the vendor's build page could not be read; the download itself decides`, `warning: the vendor's page names a build this image cannot read; ...` | the zip is downloaded and its build compared |
| `warning: https://www.crushftp.com cannot be reached; <version> <build> starts as it is` | no update this start |
| `downloading <url>` | |
| `the download holds <version> <build>, checked` | every check passed |
| `warning: the download was refused for the reason above; nothing from it is installed` | the line before names the failed check |
| `the download holds <build>, which is not newer than <build>; nothing is installed` | CrushFTP 10, which has no build page |
| `<build>: <n> files placed, <n> kept as they were; the <n> replaced files are in backup/image/<zip>` | a CrushFTP 10 or 11 update; older backups deleted beyond the newest 3 are counted at its end |
| `<build>: <n> files placed at the top` | CrushMFT 27 installed on a new volume or after a move |
| `<build> is staged; CrushLauncher checks it and puts it at the top as it starts` | a CrushMFT 27 update |
| `warning: no update this time; <version> <build> starts as it is` | the download failed |
| `warning: the update could not be installed, for the reason above; nothing was changed, and the installed build starts as it is` | the line before names the folder or file that stopped it |
| `warning: the update could not be staged, for the reason above; the installed build starts as it is` | CrushMFT 27 |
| `error: <version> could not be installed in /config, for the reason above`, `error: <version> could not be staged ...`, `error: <version> could not be put at the top ...` | a new volume or a move whose install failed |
| `error: <version> could not be downloaded, and this volume has nothing to run` | an empty volume and no download |
| `error: /config holds settings or users but no CrushFTP or CrushMFT program; ...` | |

## A move to a newer version

| Message | Meaning |
|---|---|
| `CRUSHFTP_UPGRADE=<n>: moving this volume from <version> to <version>` | |
| `warning: <version> could not be downloaded; nothing was changed, and <version> starts as it is` | |
| `<build>: <n> program entries moved to backup/image/<folder>` | the old program files are set aside |
| `<version> needs a license of its own: enter it in the admin pages after signing in` | |
| `database drivers added to plugins/lib and custom logos in WebInterface/ are in the set-aside program files under backup/image/; copy back what you need` | |
| `CRUSHFTP_UPGRADE=<n> is not newer than the installed <version>; nothing to move` | |
| `finishing the move to <version> that an earlier start began` | a move that stopped halfway |
| `error: <version> could not be downloaded to finish the move; ...` | |

## The administrator

| Message | Meaning |
|---|---|
| `the administrator <name>: the first administrator of a new volume. Its password is in <where>; ...` | |
| `the administrator <name>: the old image set this administrator's password at every start; it gets its own once. ...` | a volume the old image made |
| `warning: <variable> holds a password everyone knows, which this image does not use; ...` | `crushadmin`, `password` or `NOT DISPLAYED!` |
| `error: CRUSH_ADMIN_PASSWORD_FILE names <path>, which cannot be read`, `error: CRUSH_ADMIN_PASSWORD_FILE names an empty file` | |
| `error: no random password could be made`, `error: the administrator <name> could not be written` | |

## CrushFTP 10's libraries

| Message | Meaning |
|---|---|
| `warning: CrushFTP 10 is end of life and its vendor fixes nothing in it. ...` | at every CrushFTP 10 start |
| `<build>: plugins/lib now holds <jar> <version>, ... from the image` | the image's jars were put in place, on 10 or on an 11 that ran 10 |
| `<build> asks for bcprov-jdk18on-1.80.jar, which its zip lacks: plugins/lib/bcprov-jdk18on-1.80-resource.jar now provides it ...` | the BouncyCastle resource CrushFTP 10.8.5 asks for |
| `error: the image's BouncyCastle and Derby jars could not be put into /config/plugins/lib, ...` | |

## The server

| Message | Meaning |
|---|---|
| `warning: CrushFTP asks for 16000 open files and this container allows <n>` | the container's open-file limit is lower |
| `warning: PUID=0 runs the server as root` | |
| `warning: the container gives no CAP_NET_BIND_SERVICE, so ports below 1024 open only where the system allows it` | |
| `a restart was asked for (exit code 64); starting again` | a restart from the admin pages |
| `warning: FIPS mode could not start (exit code 78); fix what CrushMFT names before starting it again` | |
