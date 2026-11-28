---
title: How To Set The Administrator
weight: 5
---

The image makes an administrator at most once per volume: the first one on a new volume, or a one-time reset of the administrator on a volume the old image made. Every other volume keeps its administrators as they are. `.image/admin` in the volume records that this step is done; later changes to the variables below change nothing.

## A password of your own

Without a password, the administrator gets a random one of 24 letters and digits, in `/config/admin-password.txt`, readable by root only. To choose it instead:

{{< tabs >}}
{{< tab name="Docker secret" selected=true >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:2
    environment:
      CRUSH_ADMIN_USER: admin
      CRUSH_ADMIN_PASSWORD_FILE: /run/secrets/crushftp_admin
    secrets:
      - crushftp_admin
secrets:
  crushftp_admin:
    file: ./admin-password.secret
```

The file holds the password; one newline at its end is not part of it.
{{< /tab >}}
{{< tab name="Variable" >}}
```bash
docker run -d --name crushftp -e CRUSH_ADMIN_USER=admin -e CRUSH_ADMIN_PASSWORD='a long passphrase' \
  -p 8080:8080 -v /srv/crushftp/config:/config markusmcnugen/crushftp:2
```

A variable stays visible in `docker inspect`; prefer the secret.
{{< /tab >}}
{{< /tabs >}}

Set one of `CRUSH_ADMIN_PASSWORD` and `CRUSH_ADMIN_PASSWORD_FILE`, not both. The image refuses `crushadmin`, `password` and `NOT DISPLAYED!`, which everyone knows, and makes a random password instead. The password reaches CrushFTP on standard input, on no command line, and the log never shows it.

`CRUSH_ADMIN_USER` names the administrator, `crushadmin` by default. It starts with a letter or a digit and holds only letters, digits and `. _ @ -`.

## Change it

Change the password in the admin pages after signing in, then delete `admin-password.txt` if there is one:

```bash
docker exec crushftp rm /config/admin-password.txt
```

## Reset a forgotten password

The image's helper makes or resets an administrator with CrushFTP's own `-A`, reading the password from standard input. Run it on the stopped volume, as the server's user:

```bash
docker stop crushftp
docker run --rm -i -v /srv/crushftp/config:/config -w /config --entrypoint setpriv \
  markusmcnugen/crushftp:2 --reuid=99 --regid=100 --clear-groups \
  java -cp /usr/local/lib/crushftp-image CrushImage admin /config crushadmin < new-password.txt
docker start crushftp
```

`new-password.txt` holds the new password. Use your `PUID` and `PGID` in place of 99 and 100 if you set them.
