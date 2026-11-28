---
title: How To Update And Go Back
weight: 8
---

## Updates come at each start

Every start moves the installed version to the vendor's newest build of that version. A restart is the update:

```bash
docker restart crushftp
```

A newer build is installed only after its download is checked, and only when the build inside it is newer than the installed one; nothing is ever downgraded, and no other major version is installed unless `CRUSHFTP_UPGRADE` asks ([Versions And Updates](../../reference/versions-and-updates/)).

```text
crushftp-image: /config holds CrushFTP 11 11.5.5_140
crushftp-image: 11.5.5_148 is out (11.5.5_140 is installed)
crushftp-image: downloading https://www.crushftp.com/early11/CrushFTP11.zip
crushftp-image: the download holds CrushFTP 11 11.5.5_148, checked
crushftp-image: 11.5.5_148: <n> files placed, <n> kept as they were; the <n> replaced files are in backup/image/11.5.5_140-before-11.5.5_148-<time>.zip
```

When crushftp.com cannot be reached, or stalls for 60 s, the start runs the installed build and says so.

A new image, pulled with `docker pull markusmcnugen/crushftp:2` and the container made again, brings the newest Java and Alpine fixes; the image is rebuilt every week.

## What an update keeps

- **CrushFTP 10 and 11**: `users/` and the files an owner may have changed (`mime_types.txt`, `expired.html`, `favicon.ico`, `logo.png`, `AttachmentRedirectorSettings.xml`, `crushftp_init.sh`, `CrushFTP.command`, `Info.plist`, `win_service.jar`) stay as they are. Every other file the update replaces goes first into a zip in `backup/image/`, named `<old build>-before-<new build>-<time>.zip`; the newest 3 of those zips are kept.
- **CrushMFT 27**: the update is staged in `backup/updates/v<build>/`, signed files and all. CrushMFT's own launcher checks it again as it starts, puts it at the top, and keeps the version before.

## Go back to the build before

**CrushFTP 10 and 11**: stop the container and unzip the newest backup over `/config` with the image's own `unzip`, as the server's user (your `PUID:PGID` if you set them):

```bash
docker stop crushftp
docker run --rm --user 99:100 -v /srv/crushftp/config:/config -w /config --entrypoint unzip \
  markusmcnugen/crushftp:2 -o backup/image/11.5.5_140-before-11.5.5_148-<time>.zip
docker start crushftp
```

The older build runs until the next start finds the newer build again and installs it, unless updates are held.

## Hold a build

`CRUSHFTP_UPDATES=off` makes every start run the installed build without looking for a newer one, so a build you went back to stays, and a restart never changes the server:

```text
crushftp-image: CRUSHFTP_UPDATES=off: CrushFTP 11 11.5.5_140 starts as it is, without a look for a newer build
```

A held server gets none of the vendor's fixes until the variable is cleared. A new volume still gets its first download, and `CRUSHFTP_UPGRADE` still moves a volume to a newer version.

**CrushMFT 27**: CrushMFT's launcher keeps the version before. A version that fails the launcher's check as it starts is recorded in `backup/updates/bad`, and the launcher goes back to the version before it; the image never stages a version listed there again.
