---
title: How To Update And Go Back
weight: 8
---

## Updates happen at each start

Every start updates CrushMFT 27 or CrushFTP 11 to the vendor's newest build of that version, so a restart is all an update needs. CrushFTP 10 gets no updates, because its vendor removed the download.

```bash
docker restart crushftp
```

A build is installed only after its download is checked, and only when it is newer than the installed build. An installed build is never replaced with an older one, and another major version is installed only when `CRUSHFTP_UPGRADE` is set ([Versions And Updates](../../reference/versions-and-updates/)).

```text
crushftp-image: /config contains CrushFTP 11 11.5.5_140
crushftp-image: 11.5.5_148 is available (11.5.5_140 is installed)
crushftp-image: downloading https://www.crushftp.com/early11/CrushFTP11.zip
crushftp-image: the download contains CrushFTP 11 11.5.5_148 and passed its checks
crushftp-image: 11.5.5_148: <n> files installed, <n> not changed; the <n> replaced files are in backup/image/11.5.5_140-before-11.5.5_148-<time>.zip
```

If the start script cannot connect to crushftp.com, or the connection stalls for 60 s, it starts the installed build and logs a warning with the site's name.

To get the newest Java and Alpine fixes, pull a new image with `docker pull markusmcnugen/crushftp:latest` and create the container again; the image is rebuilt every week.

## What an update does not change

- **CrushFTP 11**: `users/` and the files an owner may have changed (`mime_types.txt`, `expired.html`, `favicon.ico`, `logo.png`, `AttachmentRedirectorSettings.xml`, `crushftp_init.sh`, `CrushFTP.command`, `Info.plist`, `win_service.jar`) are not replaced. Before the update replaces any other file, the file is saved in a zip in `backup/image/`, named `<old build>-before-<new build>-<time>.zip`. Only the 3 newest of those zips are saved; older ones are deleted.
- **CrushMFT 27**: the update is saved, with its signed files, in `backup/updates/v<build>/`. When CrushMFT starts, its own launcher checks the update again, installs it in `/config`, and saves the previous version.

## Go back to the previous build

**CrushFTP 10 and 11**: stop the container and unzip the newest backup over `/config` with the image's own `unzip`, as the server's user (your `PUID:PGID` if you set them):

```bash
docker stop crushftp
docker run --rm --user 99:100 -v /srv/crushftp/config:/config -w /config --entrypoint unzip \
  markusmcnugen/crushftp:latest -o backup/image/11.5.5_140-before-11.5.5_148-<time>.zip
docker start crushftp
```

An older CrushFTP 11 build runs until the next start finds the newer build and installs it again, unless updates are turned off. An older CrushFTP 10 build stays installed.

**CrushMFT 27**: CrushMFT's launcher saves the previous version. If a version fails the launcher's check at start, it is listed in `backup/updates/bad`, and the launcher goes back to the previous version; the image never prepares a version listed there as an update again.

## Stay on one build

With `CRUSHFTP_UPDATES=off`, every start runs the installed build without checking for a newer one, so a build you went back to stays installed, and a restart never changes the server:

```text
crushftp-image: CRUSHFTP_UPDATES=off: CrushFTP 11 11.5.5_140 starts without a check for a newer build
```

While updates are off, the server gets none of the vendor's fixes. A new volume still gets its first download, and `CRUSHFTP_UPGRADE` still upgrades a volume to a newer version.
