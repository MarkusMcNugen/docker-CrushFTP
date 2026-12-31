---
title: How To Run It On Unraid
weight: 1
---

## Install the template

In **Apps**, Community Applications, search for **CrushFTP** by MarkusMcNugen and install it. Without Community Applications, add `https://github.com/MarkusMcNugen/docker-templates` under **Docker**, **Template repositories**, then **Add Container** and pick **CrushFTP**.

The template sets:

| Setting | Value |
|---|---|
| Repository | `markusmcnugen/crushftp:latest` |
| Network type | Bridge |
| HTTP port | `8080`, for the web interface and the admin pages. |
| HTTPS port | `443` |
| SFTP port | `2222`, because Unraid's own SSH server uses port 22. |
| FTP port and passive ports | `21` and `2000-2100` |
| Config | `/mnt/user/appdata/crushftp`, mapped to `/config`. |
| Files | Empty. Set it to a share for users; it is mapped to `/mnt/FTP/Shared`. |
| CrushFTP version | `27` |
| Extra Parameters | `--stop-timeout=120` |

The other settings are under **Show more settings**: **CrushFTP upgrade**, **Admin user**, **Admin password**, **Java memory**, **PUID**, **PGID**, the health check's protocol and port, and the second HTTP port, `9090` ([Environment Variables](../../reference/environment-variables/)).

With `--stop-timeout=120`, CrushFTP has two minutes to finish its transfers and save its state when the container stops; Docker's default is 10 seconds.

## What the first start does

The first start finds the Config folder empty and installs the version set in **CrushFTP version**: CrushMFT 27, or CrushFTP 11 if it is set to `11` ([How To Choose A Version](../choose-a-version/)). It downloads the vendor's newest build, checks it, and creates the first administrator, `crushadmin`, with a random password in `admin-password.txt` in the Config folder, readable by root only.

Read the password from the Unraid terminal:

```bash
cat /mnt/user/appdata/crushftp/admin-password.txt
```

Then choose **WebUI** in the container's menu on the **Docker** tab, which opens `http://<server>:8080/`. Sign in as `crushadmin`, change the password, and delete the file. CrushMFT 27 lets users sign in only after a license is entered in the admin pages; the free license needs an email address.

## Give users a share

Set **Files** to the share users should have access to, such as `/mnt/user/files`, and give them access to `/mnt/FTP/Shared` in the admin pages. For more shares, add a Path for each: **Add another Path, Port, Variable, Label or Device**, type **Path** ([How To Share Host Folders](../share-host-folders/)).

The server runs as uid 99 and gid 100, Unraid's `nobody:users`, the owner of Unraid's shares, so it can write to them without any change of owner.

## Use an existing CrushFTP 10 container

A container installed from the old CrushFTP 10 template maps its folder to `/var/opt/CrushFTP10`. In the new image that path is a link to `/config`, so the container works with the new image and stays on CrushFTP 10, without updates ([How To Move From The Old Image](../come-from-the-old-image/)). Set **CrushFTP upgrade** to `27` or `11` to upgrade it ([How To Move To A Newer Version](../move-to-a-newer-version/)).
