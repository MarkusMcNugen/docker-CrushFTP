---
title: How To Set The Administrator
weight: 5
---

The image creates or resets an administrator at most once per volume: it creates the first administrator on a new volume, or resets the administrator once on a volume made by the old image. On every other volume the administrators are not changed. The file `.image/admin` in the volume records that this step is done; changing the variables below later has no effect.

## A password of your own

If you set no password, the administrator gets a random password of 24 letters and digits, in `/config/admin-password.txt`, readable by root only. To set the password yourself:

{{< tabs >}}
{{< tab name="Docker secret" selected=true >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:latest
    environment:
      CRUSH_ADMIN_USER: admin
      CRUSH_ADMIN_PASSWORD_FILE: /run/secrets/crushftp_admin
    secrets:
      - crushftp_admin
secrets:
  crushftp_admin:
    file: ./admin-password.secret
```

The file contains the password. A single newline at the end of the file is not part of the password.
{{< /tab >}}
{{< tab name="Variable" >}}
```bash
docker run -d --name crushftp -e CRUSH_ADMIN_USER=admin -e CRUSH_ADMIN_PASSWORD='a long passphrase' \
  -p 8080:8080 -v /srv/crushftp/config:/config markusmcnugen/crushftp:latest
```

A variable is visible in `docker inspect`, so a secret is safer.
{{< /tab >}}
{{< /tabs >}}

Set either `CRUSH_ADMIN_PASSWORD` or `CRUSH_ADMIN_PASSWORD_FILE`, not both. The image does not use `crushadmin`, `password` or `NOT DISPLAYED!`, which are widely known, and creates a random password instead. The password is passed to CrushFTP on standard input, never on a command line, and the log never shows it.

`CRUSH_ADMIN_USER` sets the administrator's user name, `crushadmin` by default. The name must start with a letter or a digit and contain only letters, digits and `. _ @ -`.

## Change it

Change the password in the admin pages after signing in, then delete `admin-password.txt` if there is one:

```bash
docker exec crushftp rm /config/admin-password.txt
```

## Reset a forgotten password

The image's helper creates or resets an administrator with CrushFTP's own `-A` option, reading the password from standard input. Stop the container, then run the helper on the volume as the server's user:

```bash
docker stop crushftp
docker run --rm -i -v /srv/crushftp/config:/config -w /config --entrypoint setpriv \
  markusmcnugen/crushftp:latest --reuid=99 --regid=100 --clear-groups \
  java -cp /usr/local/lib/crushftp-image CrushImage admin /config crushadmin < new-password.txt
docker start crushftp
```

`new-password.txt` contains the new password. Use your `PUID` and `PGID` in place of 99 and 100 if you set them.
