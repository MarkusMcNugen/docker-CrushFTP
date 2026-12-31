---
title: How To Build And Test
weight: 9
---

## Build the image

```bash
git clone https://github.com/MarkusMcNugen/docker-CrushFTP
cd docker-CrushFTP
docker build -t crushftp:dev .
```

The build compiles the image's helper with the JDK, downloads the BouncyCastle and Derby jars for CrushFTP 10 volumes and checks each against its pinned SHA-256, and copies them with the start scripts onto the Java 25 runtime on Alpine. The image does not contain CrushFTP: each version is downloaded from the vendor at a container's first start.

## Run the tests

```bash
tests/run-tests.sh crushftp:dev
```

Without an image argument the script builds one first. The tests run against the vendor's real downloads, so they need internet access and take a while. Every scenario starts containers on its own folders and removes them at the end.

| Scenario | What it checks |
|---|---|
| `helper` | The helper accepts the vendor's 11 and 27 zips and rejects altered ones: a file changed after signing, a changed release.txt, an unknown signing root, names that would put a file outside the folder, a name listed twice, a cut-off zip, and a file whose CRC is wrong. |
| `fresh27`, `fresh11` | A new volume of each version: the download, the first administrator, the password file's owner and mode, the server's user and capabilities, a web sign-in, an SFTP upload on 11, a second start that installs nothing, and a stop. |
| `own10` | A new CrushFTP 10 volume with a `CrushFTP10.zip` in it: no download, the first administrator, a web sign-in, a second start that installs nothing, the zip unchanged, and the warning about versions older than 10.8.5. |
| `legacy` | A CrushFTP 10 volume made by the old image: the old path, no download, the change of owner, the one-time password reset, the template password the image does not use, the BouncyCastle and Derby jars that replace the vulnerable ones, an SFTP upload, that CrushFTP finds every class it loads, and Derby 10.17 opening the old databases. |
| `update` | An installed 11 changed to look older: no update with `CRUSHFTP_UPDATES=off`, then the update, its backup, and the backups cut to the 3 newest. Then the same volume without its program files, which `CRUSHFTP_UPGRADE=27` installs again. |
| `upgrade` | An installed 10 to 11 to 27 with `CRUSHFTP_UPGRADE`, the program files moved into `backup/image/`, and 11 opening the databases 10 created. |
| `volumes` | Two volumes mapped to `/config`, an unknown version, CrushFTP 10 on an empty volume without its zip or with the wrong one, an unreadable memory size, an unknown `CRUSHFTP_UPDATES`, and no volume at all. |
| `hardened` | The capabilities in compose.yaml are enough to start the server and accept connections. |

Run a few with `SCENARIOS`, and under Podman with `ENGINE`:

```bash
SCENARIOS="fresh27 helper" tests/run-tests.sh crushftp:dev
ENGINE=podman tests/run-tests.sh crushftp:dev
```

`own10`, `legacy` and `upgrade` need CrushFTP 10's zip, which the vendor no longer offers. If you have a copy, set `CRUSHFTP10_ZIP` to its path. Without it, the script skips the three scenarios and lists them at the end:

```bash
CRUSHFTP10_ZIP=~/CrushFTP10.zip tests/run-tests.sh crushftp:dev
```

The script ends with the number of passed, failed and skipped checks, and the name of each failed or skipped one; its exit status is not zero when any check failed.
