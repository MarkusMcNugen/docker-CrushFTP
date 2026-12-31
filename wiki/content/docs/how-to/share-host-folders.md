---
title: How To Share Host Folders
weight: 7
---

Put users' files in separate folders on the host, mapped as additional volumes, not in `/config`.

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker run -d --name crushftp \
  -p 2222:2222 -p 8080:8080 \
  -v /srv/crushftp/config:/config \
  -v /srv/shared:/mnt/files \
  -v /srv/backups:/mnt/backups:ro \
  markusmcnugen/crushftp:latest
```
{{< /tab >}}
{{< tab name="Docker Compose" >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:latest
    volumes:
      - ./config:/config
      - /srv/shared:/mnt/files
      - /srv/backups:/mnt/backups:ro
```
{{< /tab >}}
{{< tab name="Unraid" >}}
Set **Files** to the share, such as `/mnt/user/files`; it is mapped to `/mnt/FTP/Shared`. For each additional share choose **Add another Path, Port, Variable, Label or Device**, type **Path**, with a container path such as `/mnt/FTP/Backups`.
{{< /tab >}}
{{< /tabs >}}

Then give users access to each folder in the admin pages, by its path inside the container, such as `/mnt/files/`. A volume mapped with `:ro` is read-only, whatever permissions the user has.

## Ownership

The server runs as `PUID:PGID`, 99 and 100 unless you set them, and the image changes the owner of `/config` only. Every other folder must already be readable by that user, and writable where users upload:

```bash
sudo chown -R 99:100 /srv/shared
```

Or set `PUID` and `PGID` to the folder's owner ([How To Harden The Container](../harden-the-container/#your-own-user-and-group)). On Unraid the shares are owned by `nobody:users`, 99 and 100, so they work without changes.

If the server cannot write an upload, the client shows a permission error, and CrushFTP's log in `/config/logs` shows the path.

## Map only one folder onto /config

`/var/opt/CrushFTP10`, `/var/opt/CrushFTP11`, `/var/opt/CrushMFT27`, `/app/CrushFTP11` and `/app/CrushMFT27` are all links to `/config`, so an old mapping still works. If two of them are mapped at once, one would hide the other, so the start script stops with an error ([How To Fix A Failure](../fix-a-failure/#two-folders-are-mapped-to-config)).
