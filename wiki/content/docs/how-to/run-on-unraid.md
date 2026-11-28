---
title: How To Run It On Unraid
weight: 1
---

## Install the template

In **Apps**, Community Applications, search for **CrushFTP** by MarkusMcNugen and install it. Without Community Applications, add `https://github.com/MarkusMcNugen/docker-templates` under **Docker**, **Template repositories**, then **Add Container** and pick **CrushFTP**.

The template fills in:

| Setting | Value |
|---|---|
| Repository | `markusmcnugen/crushftp:2` |
| Network type | Bridge |
| HTTP port | `8080`, the web UI and the admin pages |
| HTTPS port | `443` |
| SFTP port | `2222`; Unraid's own SSH server listens on 22 |
| FTP port and passive ports | `21` and `2000-2100` |
| Config | `/mnt/user/appdata/crushftp`, mapped to `/config` |
| Files | empty; a share to give users, mapped to `/mnt/FTP/Shared` |
| CrushFTP version | `27` |
| Extra Parameters | `--stop-timeout=120` |

**Show more settings** holds the rest: **CrushFTP upgrade**, **Admin user**, **Admin password**, **Java memory**, **PUID**, **PGID**, the health check's protocol and port, and the second HTTP port, `9090` ([Environment Variables](../../reference/environment-variables/)).

`--stop-timeout=120` gives CrushFTP two minutes to finish its transfers and write its state when the container stops; Docker's default is 10 seconds.

## What the first start does

The first start finds the Config folder empty and installs the version **CrushFTP version** names, CrushMFT 27 unless it says 10 or 11 ([How To Choose A Version](../choose-a-version/)). It downloads the vendor's newest build, checks it, and makes the first administrator, `crushadmin`, with a random password in `admin-password.txt` in the Config folder, readable by root only.

Read the password from the Unraid terminal:

```bash
cat /mnt/user/appdata/crushftp/admin-password.txt
```

Then choose **WebUI** in the container's menu on the **Docker** tab, which opens `http://<server>:8080/`. Sign in as `crushadmin`, change the password, and delete the file. CrushMFT 27 serves users once it has a license; the admin pages ask for one, and the free license needs an email address.

## Give users a share

Set **Files** to the share users should reach, such as `/mnt/user/files`, and give it to them in the admin pages as `/mnt/FTP/Shared`. For more shares, add a Path for each: **Add another Path, Port, Variable, Label or Device**, type **Path** ([How To Share Host Folders](../share-host-folders/)).

The server runs as uid 99 and gid 100, Unraid's `nobody:users`, the owner of Unraid's shares, so it can write to them as they are.

## Keep an existing CrushFTP 10

A container installed from the old CrushFTP 10 template maps its folder to `/var/opt/CrushFTP10`. That path leads to `/config`, so the container keeps working with the new image, and keeps CrushFTP 10 ([How To Come From The Old Image](../come-from-the-old-image/)). Set **CrushFTP upgrade** to `11` or `27` to move it on ([How To Move To A Newer Version](../move-to-a-newer-version/)).
