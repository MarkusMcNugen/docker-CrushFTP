---
title: How To Move From The Old Image
weight: 4
---

The image before version 2 ran CrushFTP 10 with its folder mapped to `/var/opt/CrushFTP10`. Start version 2 on the same folder, mapped to the same path; no files need to be moved.

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker pull markusmcnugen/crushftp:latest
docker stop crushftp && docker rm crushftp
docker run -d --name crushftp \
  -p 21:21 -p 443:443 -p 2000-2100:2000-2100 -p 2222:2222 -p 8080:8080 -p 9090:9090 \
  -v /srv/crushftp:/var/opt/CrushFTP10 markusmcnugen/crushftp:latest
```
{{< /tab >}}
{{< tab name="Unraid" >}}
Edit the container and set **Repository** to `markusmcnugen/crushftp:latest`; leave the folder mapping as it is. The newer template from Community Applications maps the folder to `/config` instead and sets the image's variables ([How To Run It On Unraid](../run-on-unraid/)).
{{< /tab >}}
{{< /tabs >}}

## What the first start does

```text
crushftp-image: changing the owner of <n> files and folders in /config to 99:100
crushftp-image: /config contains CrushFTP 10 10.8.5_12
crushftp-image: warning: CRUSH_ADMIN_PASSWORD contains a default password that is public, and this image does not use it; the administrator gets a random one instead
crushftp-image: the administrator crushadmin: the old image set this administrator's password at every start, so this start sets a new one, once. The password is in /config/admin-password.txt, readable by root only. Sign in, change the password, and delete the file if there is one
```

- In the image, `/var/opt/CrushFTP10` is a link to `/config`, so the folder works at the path it is mapped to.
- The old image ran CrushFTP as root. The first start changes the owner of every file and folder in the volume to uid 99 and gid 100, the user the server runs as, or to `PUID` and `PGID`. This includes a folder that Unraid had already set to `nobody:users`. Only root's password file and the image's own records stay owned by root.
- The old image set the administrator's password at every restart, to the template's `crushadmin` or to the literal text `NOT DISPLAYED!`, so anyone who knew it could sign in. The first start sets a new random password for that administrator, once, in `admin-password.txt`, and after that never changes administrator accounts.
- CrushFTP 10 stays installed, without updates, because its vendor removed the download. The volume is upgraded to a newer version only when you set `CRUSHFTP_UPGRADE` ([How To Move To A Newer Version](../move-to-a-newer-version/)).
- BouncyCastle and Derby in `plugins/lib` are replaced with fixed releases; the statistics and sync databases stay in the same format ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)).

Read the new password, sign in at `http://<server>:8080/`, change it, and delete the file:

```bash
docker exec crushftp cat /config/admin-password.txt
docker exec crushftp rm /config/admin-password.txt
```

The image does not use the old template's `CRUSH_ADMIN_PASSWORD=crushadmin`, nor `password` or `NOT DISPLAYED!`. If `CRUSH_ADMIN_PASSWORD` is set to a password of your own, that password is used for this one reset instead of a random one ([How To Set The Administrator](../set-the-administrator/)).
