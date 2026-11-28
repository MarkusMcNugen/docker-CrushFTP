---
title: How To Move To A Newer Version
weight: 3
---

An installed volume keeps its major version at every start. `CRUSHFTP_UPGRADE` moves it to a newer one: `11` from CrushFTP 10, or `27` from CrushFTP 10 or 11. Each version needs a license of its own from the vendor.

## Move

Start the container once with the variable set:

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker stop crushftp && docker rm crushftp
docker run -d --name crushftp -e CRUSHFTP_UPGRADE=27 \
  -p 21:21 -p 443:443 -p 2000-2100:2000-2100 -p 2222:2222 -p 8080:8080 -p 9090:9090 \
  -v /srv/crushftp/config:/config markusmcnugen/crushftp:2
```
{{< /tab >}}
{{< tab name="Docker Compose" >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:2
    environment:
      CRUSHFTP_UPGRADE: "27"
```

Then `docker compose up -d`.
{{< /tab >}}
{{< tab name="Unraid" >}}
Edit the container, open **Show more settings**, set **CrushFTP upgrade** to `27`, and apply.
{{< /tab >}}
{{< /tabs >}}

The start logs the move:

```text
crushftp-image: /config holds CrushFTP 11 11.5.5_148
crushftp-image: CRUSHFTP_UPGRADE=27: moving this volume from CrushFTP 11 to CrushMFT 27
crushftp-image: downloading https://www.crushftp.com/early27/CrushMFT27.zip
crushftp-image: the download holds CrushMFT 27 27.0.0_2374, checked
crushftp-image: 11.5.5_148: 10 program entries moved to backup/image/CrushFTP11-11.5.5_148-program
crushftp-image: 27.0.0_2374: 1677 files placed at the top
crushftp-image: CrushMFT 27 needs a license of its own: enter it in the admin pages after signing in
```

Leaving the variable set is harmless: once the volume runs the newer version, a start logs that there is nothing to move.

## What moves along, and what is set aside

The download is checked before anything changes; if it cannot be downloaded or is refused, the old version starts as it was. Then:

- The old version's program files go into `backup/image/CrushFTP<version>-<build>-program/`: `CrushFTP.jar`, `plugins/`, `WebInterface/`, the start scripts and the readme files.
- Settings, users, jobs, keys, logs and the statistics and sync databases stay where they are, and the new version is installed beside them. CrushMFT 27 takes over CrushFTP 11's settings at its first start.
- Database drivers you added to `plugins/lib` and logos in `WebInterface/` stay in the set-aside folder; copy back what you need.
- Administrators and their passwords stay as they are.

A volume that ran CrushFTP 10 under this image keeps the image's Derby 10.17.1.0 after moving to 11, since CrushFTP 11's Derby 10.14 cannot open a database Derby 10.17 made ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/#the-databases)).

## A move that stopped halfway

A start that stops after setting the old files aside, by a crash or a stop, leaves `.image/upgrade` naming the target. The next start logs `finishing the move to CrushMFT 27 that an earlier start began`, downloads it again and installs it.

## Going back

There is no move to an older version. The set-aside folder holds the old program files: to run the old version again, stop the container, move the new version's program files out of `/config`, and move the set-aside ones back.
