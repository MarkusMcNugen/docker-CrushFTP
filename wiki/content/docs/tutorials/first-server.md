---
title: Your First Server
weight: 1
---

This tutorial starts a server in an empty folder, signs in as its administrator, adds a user and uploads a file as that user over SFTP. It takes a few minutes, most of it for the first download.

## Start the container

Make a folder for the server and one for the users' files, then start the image:

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
mkdir -p /srv/crushftp/config /srv/crushftp/files
docker run -d --name crushftp --restart unless-stopped \
  -p 21:21 -p 443:443 -p 2000-2100:2000-2100 -p 2222:2222 -p 8080:8080 -p 9090:9090 \
  -v /srv/crushftp/config:/config \
  -v /srv/crushftp/files:/mnt/files \
  markusmcnugen/crushftp:latest
```
{{< /tab >}}
{{< tab name="Docker Compose" >}}
Save the repository's [compose.yaml](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/compose.yaml) in `/srv/crushftp`, then:

```bash
cd /srv/crushftp
mkdir -p config files
docker compose up -d
```

It maps `./config` and `./files` the same way, and adds every hardening option the image supports ([How To Harden The Container](../../how-to/harden-the-container/)).
{{< /tab >}}
{{< /tabs >}}

The first start finds an empty volume and installs CrushMFT 27, the vendor's current version. To follow the start in the log:

```bash
docker logs -f crushftp
```

```text
crushftp-image: changing the owner of 1 files and folders in /config to 99:100
crushftp-image: the volume is empty: installing the newest build of CrushMFT 27
crushftp-image: downloading https://www.crushftp.com/early27/CrushMFT27.zip
crushftp-image: the download contains CrushMFT 27 27.0.0_2374 and passed its checks
crushftp-image: 27.0.0_2374: 1677 files installed at the top of the volume
crushftp-image: the administrator crushadmin: the first administrator of a new volume. The password is in /config/admin-password.txt, readable by root only. Sign in, change the password, and delete the file if there is one
```

The download is about 42 MB. Before anything is installed, the start script checks the vendor's signatures over the release and every file's SHA-256 ([Security Model](../../explanation/security-model/)). Your build number will be newer. Press Ctrl+C to stop following the log; the server continues to run.

## Sign in

The first administrator is `crushadmin`, with a random password that only root can read:

```bash
docker exec crushftp cat /config/admin-password.txt
```

Open `http://<server>:8080/` and sign in as `crushadmin` with that password. Change the password in the admin pages, then delete the file:

```bash
docker exec crushftp rm /config/admin-password.txt
```

CrushMFT 27 lets users sign in only after a license is entered. The admin pages show the license form at the first sign-in; the free license needs an email address.

## Add a user

Add a user named `alice` in the admin pages' user manager, with `/mnt/files/` as the home folder and permission to upload.

CrushFTP 10 and 11 can also add users from the command line. Run the command as the account the server runs as. `FULL` means every permission in the folder:

```bash
docker exec -w /config crushftp setpriv --reuid=99 --regid=100 --clear-groups \
  java -jar CrushFTP.jar -u alice 'a-long-password' /mnt/files/ FULL "" "" ""
```

## Upload a file

SFTP uses port 2222:

```bash
sftp -P 2222 alice@<server>
```

At the `sftp>` prompt, `put notes.txt` uploads a file, `ls -l` lists the folder and `bye` ends the session. The file is saved in `/srv/crushftp/files` on the host, owned by uid 99 and gid 100, the account the server runs as.

## What you have

- `/srv/crushftp/config` contains CrushMFT: its program, settings, users, jobs, keys and logs ([The /config Volume](../../reference/config-volume/)).
- At each restart the start script checks for a newer build and, if there is one, installs it after the same checks ([How To Update And Go Back](../../how-to/update-and-go-back/)).
- FTP uses port 21, HTTPS 443, SFTP 2222 and HTTP 8080 ([Ports](../../reference/ports/)).

Next: [How To Share Host Folders](../../how-to/share-host-folders/) for more folders, or [How To Harden The Container](../../how-to/harden-the-container/).
