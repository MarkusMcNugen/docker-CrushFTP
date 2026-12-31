---
title: How To Move To A Newer Version
weight: 3
---

An installed volume stays on its major version at every start. `CRUSHFTP_UPGRADE` upgrades it to a newer one: `11` from CrushFTP 10, or `27` from CrushFTP 10 or 11. Each version needs its own license from the vendor.

## Upgrade

Start the container once with the variable set:

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker stop crushftp && docker rm crushftp
docker run -d --name crushftp -e CRUSHFTP_UPGRADE=27 \
  -p 21:21 -p 443:443 -p 2000-2100:2000-2100 -p 2222:2222 -p 8080:8080 -p 9090:9090 \
  -v /srv/crushftp/config:/config markusmcnugen/crushftp:latest
```
{{< /tab >}}
{{< tab name="Docker Compose" >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:latest
    environment:
      CRUSHFTP_UPGRADE: "27"
```

Then `docker compose up -d`.
{{< /tab >}}
{{< tab name="Unraid" >}}
Edit the container, open **Show more settings**, set **CrushFTP upgrade** to `27`, and apply.
{{< /tab >}}
{{< /tabs >}}

The start script logs the upgrade:

```text
crushftp-image: /config contains CrushFTP 11 11.5.5_148
crushftp-image: CRUSHFTP_UPGRADE=27: upgrading this volume from CrushFTP 11 to CrushMFT 27
crushftp-image: downloading https://www.crushftp.com/early27/CrushMFT27.zip
crushftp-image: the download contains CrushMFT 27 27.0.0_2374 and passed its checks
crushftp-image: 11.5.5_148: 10 program entries moved to backup/image/CrushFTP11-11.5.5_148-program
crushftp-image: 27.0.0_2374: 1677 files installed at the top of the volume
crushftp-image: CrushMFT 27 needs its own license: enter it in the admin pages after you sign in
```

You can leave the variable set. Once the volume runs the newer version, each start logs that `CRUSHFTP_UPGRADE` is not newer than the installed version, and changes nothing.

## What stays in place, and what is moved to backup/image/

The download is checked before anything changes. If it cannot be downloaded or fails a check, the old version starts as it was. Then:

- The old version's program files are moved into `backup/image/CrushFTP<version>-<build>-program/`: `CrushFTP.jar`, `plugins/`, `WebInterface/`, the start scripts and the readme files.
- Settings, users, jobs, keys, logs and the statistics and sync databases stay where they are, and the new version is installed next to them. CrushMFT 27 uses CrushFTP 11's settings from its first start.
- Database drivers you added to `plugins/lib` and logos in `WebInterface/` are moved into `backup/image/` with the program files; copy back what you need.
- Administrators and their passwords stay as they are.

A volume that ran CrushFTP 10 under this image still uses the image's Derby 10.17.1.0 after the upgrade to 11, because CrushFTP 11's Derby 10.14 cannot open a database made by Derby 10.17 ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/#the-databases)).

## An upgrade that stopped halfway

If a start stops after the old program files were moved into `backup/image/`, because of a crash or a stop, the file `.image/upgrade` records the target version. The next start logs `finishing the upgrade to CrushMFT 27 that an earlier start began`, downloads the new version again and installs it.

## Going back

The image never changes a volume to an older version. The folder in `backup/image/` contains the old program files. To run the old version again, stop the container, move the new version's program files out of `/config`, and move the old ones back. Keep CrushFTP 10's folder in `backup/image/` until you no longer need it, because its vendor removed the download.
