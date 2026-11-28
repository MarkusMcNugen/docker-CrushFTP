---
title: How To Come From The Old Image
weight: 4
---

The image before version 2 ran CrushFTP 10 with its folder mapped to `/var/opt/CrushFTP10`. Start version 2 on the same folder, mapped where it was; nothing has to move.

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker pull markusmcnugen/crushftp:2
docker stop crushftp && docker rm crushftp
docker run -d --name crushftp \
  -p 21:21 -p 443:443 -p 2000-2100:2000-2100 -p 2222:2222 -p 8080:8080 -p 9090:9090 \
  -v /srv/crushftp:/var/opt/CrushFTP10 markusmcnugen/crushftp:2
```
{{< /tab >}}
{{< tab name="Unraid" >}}
Edit the container and set **Repository** to `markusmcnugen/crushftp:2`; the folder mapping stays as it is. The newer template from Community Applications also maps the folder to `/config`, and fills in the variables below ([How To Run It On Unraid](../run-on-unraid/)).
{{< /tab >}}
{{< /tabs >}}

## What the first start does

```text
crushftp-image: giving /config to 99:100: <n> of its files and folders belonged to another user
crushftp-image: /config holds CrushFTP 10 10.8.5_16
crushftp-image: warning: CRUSH_ADMIN_PASSWORD holds a password everyone knows, which this image does not use; the administrator gets a random one instead
crushftp-image: the administrator crushadmin: the old image set this administrator's password at every start; it gets its own once. Its password is in /config/admin-password.txt, readable by root only; sign in, change it, and delete the file if there is one
```

- `/var/opt/CrushFTP10` leads to `/config`, so the folder is used where it is mapped.
- The old image ran CrushFTP as root. Every file and folder in the volume now belongs to uid 99 and gid 100, the user the server runs as, or to `PUID` and `PGID`, even where Unraid had already given the folder itself to `nobody:users`. Only root's password file and the image's own records stay root's.
- The old image set the administrator's password at every restart, to the template's `crushadmin` or to the literal text `NOT DISPLAYED!`, so anyone who knew it could sign in. The first start gives that administrator a new random password, once, in `admin-password.txt`, and never touches administrators again.
- CrushFTP 10 stays: nothing moves the volume to a newer version unless `CRUSHFTP_UPGRADE` asks ([How To Move To A Newer Version](../move-to-a-newer-version/)).
- BouncyCastle and Derby in `plugins/lib` are replaced with fixed releases; the statistics and sync databases keep their format ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)).

Read the new password, sign in at `http://<server>:8080/`, change it, and delete the file:

```bash
docker exec crushftp cat /config/admin-password.txt
docker exec crushftp rm /config/admin-password.txt
```

The old template's `CRUSH_ADMIN_PASSWORD=crushadmin` is refused, as are `password` and `NOT DISPLAYED!`. A password of your own in `CRUSH_ADMIN_PASSWORD` is used for that one reset instead of a random one ([How To Set The Administrator](../set-the-administrator/)).
