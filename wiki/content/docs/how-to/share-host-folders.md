---
title: How To Share Host Folders
weight: 7
---

Users' files belong in folders of their own on the host, mapped as further volumes, not in `/config`.

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker run -d --name crushftp \
  -p 2222:2222 -p 8080:8080 \
  -v /srv/crushftp/config:/config \
  -v /srv/shared:/mnt/files \
  -v /srv/backups:/mnt/backups:ro \
  markusmcnugen/crushftp:2
```
{{< /tab >}}
{{< tab name="Docker Compose" >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:2
    volumes:
      - ./config:/config
      - /srv/shared:/mnt/files
      - /srv/backups:/mnt/backups:ro
```
{{< /tab >}}
{{< tab name="Unraid" >}}
Set **Files** to the share, such as `/mnt/user/files`; it is mapped to `/mnt/FTP/Shared`. For each further share choose **Add another Path, Port, Variable, Label or Device**, type **Path**, with a container path such as `/mnt/FTP/Backups`.
{{< /tab >}}
{{< /tabs >}}

Then give each folder to users in the admin pages, by its path inside the container, such as `/mnt/files/`. A volume mapped `:ro` stays read-only whatever the user's permissions say.

## Ownership

The server runs as `PUID:PGID`, 99 and 100 unless you set them, and the image gives only `/config` to that user. Each further folder must already be readable, and writable where users upload, by that user:

```bash
sudo chown -R 99:100 /srv/shared
```

Or set `PUID` and `PGID` to the folder's owner ([How To Harden The Container](../harden-the-container/#your-own-user-and-group)). On Unraid the shares belong to `nobody:users`, 99 and 100, so they work as they are.

An upload the server cannot write fails in the client with a permission error, and CrushFTP's log in `/config/logs` names the path.

## Map only one folder onto /config

`/var/opt/CrushFTP10`, `/var/opt/CrushFTP11`, `/var/opt/CrushMFT27`, `/app/CrushFTP11` and `/app/CrushMFT27` all lead to `/config`, so an old mapping keeps working. Two of them mapped at once would hide one another, and the start refuses ([How To Fix A Failure](../fix-a-failure/#volumes-are-mapped-onto-config)).
