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

The build compiles the image's helper with the JDK, downloads the BouncyCastle and Derby jars CrushFTP 10 volumes get and checks each against its pinned SHA-256, and copies them with the start scripts onto the Java 25 runtime on Alpine. It holds no CrushFTP: each version comes from the vendor at a container's first start.

## Run the tests

```bash
tests/run-tests.sh crushftp:dev
```

Without an image argument the script builds one first. The tests run against the vendor's real downloads, so they need internet access and take a while; every scenario starts containers on folders of its own and removes them at the end.

| Scenario | Checks |
|---|---|
| `helper` | the helper accepts the vendor's 11 and 27 zips and refuses altered ones: a file changed after signing, a changed release.txt, an unknown signing root, names that would leave the folder, a name listed twice, a cut-off zip, an entry whose CRC is wrong |
| `fresh27`, `fresh11`, `fresh10` | a new volume of each version: the download, the first administrator, the password file's owner and mode, the server's user and capabilities, a web sign-in, an SFTP upload on 10 and 11, a second start that installs nothing, and a stop |
| `fresh10` | also the BouncyCastle and Derby jars put in place, that CrushFTP finds every class it loads, and the databases Derby makes |
| `legacy` | a volume as the old image left it: the old path, the owner change, the one-time password reset, the refused template password, and Derby 10.17 opening the old databases |
| `update` | an installed 11 made to look older: held by `CRUSHFTP_UPDATES=off`, then the update, its backup, and the backups pruned to the newest 3 |
| `upgrade` | 10 to 11 to 27 with `CRUSHFTP_UPGRADE`, the set-aside program files, and 11 opening the databases 10 made |
| `volumes` | two volumes onto `/config`, an unknown version, an unreadable memory size, an unknown `CRUSHFTP_UPDATES`, and no volume at all |
| `hardened` | the capabilities compose.yaml grants are enough to start and serve |

Run a few with `SCENARIOS`, and under Podman with `ENGINE`:

```bash
SCENARIOS="fresh27 helper" tests/run-tests.sh crushftp:dev
ENGINE=podman tests/run-tests.sh crushftp:dev
```

The script ends with the count of passed and failed checks, and the name of each failed one; its exit status is not zero when any failed.
