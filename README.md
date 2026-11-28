<p align="center">
  <img src="https://raw.githubusercontent.com/MarkusMcNugen/docker-templates/master/crushftp10/crushftp.png" alt="CrushFTP" width="96">
</p>

# CrushFTP

CrushFTP 10 and 11 or CrushMFT 27 in one image. It installs the version you choose into its volume, moves it to the vendor's newest build at each start after checking the download, and runs it as an unprivileged user.

[![Docker Hub](https://img.shields.io/docker/v/markusmcnugen/crushftp?sort=semver&label=docker%20hub)](https://hub.docker.com/r/markusmcnugen/crushftp)
[![License](https://img.shields.io/github/license/MarkusMcNugen/docker-CrushFTP)](LICENSE)

## Features

- One image for CrushFTP 10 and 11 and CrushMFT 27. An empty volume gets CrushMFT 27 unless `CRUSHFTP_VERSION` names another.
- The vendor's newest build of the installed version at each start, downloaded only when it is newer. Never a downgrade, and never another major version unless `CRUSHFTP_UPGRADE` asks for one.
- Every download checked before anything is installed: HTTPS, every entry's CRC and size, safe file names, and for CrushMFT 27 the vendor's Ed25519 signatures and every file's SHA-256.
- No default password. The first administrator gets a random one in a file only root can read, and the log never shows it.
- The server runs as uid 99 and gid 100, Unraid's `nobody:users`, keeping only the right to open ports below 1024.
- Java 25, the long-term-support release, at its newest update, which has the fix for Java4Shell (CVE-2026-114938).
- CrushFTP 10's vulnerable BouncyCastle and Derby jars replaced with fixed releases at every start ([details](#crushftp-10s-libraries)).
- Volumes from the old image and from the vendor's images work where they are already mapped.
- Rebuilt every week for amd64 and arm64.

## Quick start

```bash
docker run -d --name crushftp --restart unless-stopped \
  -p 21:21 -p 443:443 -p 2000-2100:2000-2100 -p 2222:2222 -p 8080:8080 -p 9090:9090 \
  -v /srv/crushftp:/config \
  markusmcnugen/crushftp:2
docker exec crushftp cat /config/admin-password.txt
```

The first start downloads CrushMFT 27 (about 34 MB), checks it, and makes the administrator `crushadmin`; the second line prints its password. Sign in at `http://<host>:8080/`, change the password, and delete the file. CrushMFT 27 serves users only once it has a license, which the admin pages ask for; its free license needs an email address.

For CrushFTP 11 or 10 add `-e CRUSHFTP_VERSION=11` (or `10`) to the first start. [compose.yaml](compose.yaml) is the same with every hardening option the image supports. On Unraid, install CrushFTP from Community Applications.

## Coming from the old image

The image before version 2, built on CrushFTP 10, set the administrator's password to the literal text `NOT DISPLAYED!` at every restart after the first. Anyone who knew that could sign in as administrator. On its first start, this image gives that administrator a new random password, once, in `admin-password.txt` in the volume, and never touches it again. Change it after signing in.

A volume mapped at `/var/opt/CrushFTP10`, as the old image's template does, keeps working unchanged, and so does its CrushFTP 10: nothing moves it to a newer version unless `CRUSHFTP_UPGRADE` is set. The first start gives the volume's files to uid 99 and gid 100.

## Versions and updates

| Version | The vendor's status | How a start looks for a newer build |
|---|---|---|
| CrushMFT 27 | current | reads `version27_build.html` (about 11 kB), downloads `early27/CrushMFT27.zip` only when newer |
| CrushFTP 11 | sunset: security fixes only | reads `version11_build.html` (about 62 kB), downloads `early11/CrushFTP11.zip` only when newer |
| CrushFTP 10 | end of life | downloads `early10/CrushFTP10.zip` (about 93 MB), since the vendor publishes no build page for 10 |

A start installs a download only when its own build, read from inside it, is newer than the installed one. Before a CrushFTP 10 or 11 update it zips every file it replaces into `backup/image/`, keeping the newest 3 of those zips, and it leaves `users/` and the files an owner may have changed (`mime_types.txt`, `expired.html`, `favicon.ico` and the like) as they are. A CrushMFT 27 update is staged in `backup/updates/`, where CrushMFT's own launcher checks it again, puts it in place and keeps the version before to go back to.

When crushftp.com cannot be reached, or stalls for 60 s, the start runs the installed build and says so. An empty volume stops with an error instead, having nothing to run.

`CRUSHFTP_UPGRADE=11` or `27` moves a volume to a newer major version. The old program files go into `backup/image/`, the new version is installed beside the settings, users, jobs and keys, and CrushMFT 27 takes over CrushFTP 11's settings at its first start. Each major version needs a license of its own. Database drivers you added to `plugins/lib` and logos in `WebInterface/` stay in the set-aside files; copy back what you need.

## Settings

<details>
<summary><b>Environment variables</b></summary>

| Variable | Default | Does |
|---|---|---|
| `CRUSHFTP_VERSION` | `27` | the version an empty volume gets: `10`, `11` or `27`. An installed volume keeps its own. |
| `CRUSHFTP_UPGRADE` | | moves an installed volume to a newer major version: `11` or `27` |
| `CRUSH_ADMIN_USER` | `crushadmin` | the first administrator's name |
| `CRUSH_ADMIN_PASSWORD` | | that administrator's password, instead of a random one |
| `CRUSH_ADMIN_PASSWORD_FILE` | | a file holding that password, such as a Docker secret |
| `CRUSHFTP_MEMORY` | half the container's memory | the most memory Java's heap may use, as `2g` or `1536m` |
| `PUID`, `PGID` | `99`, `100` | the user and group the server runs as and the volume belongs to |
| `CRUSH_ADMIN_PROTOCOL`, `CRUSH_ADMIN_PORT` | `http`, `8080` | where the health check asks |
| `TZ` | `UTC` | the time zone of the server's log |

The administrator variables apply only when the image makes or resets that administrator. Later changes to them change nothing.

</details>

## Volumes and ports

`/config` is the CrushFTP folder: the program, its settings, users, jobs, keys and logs. `/var/opt/CrushFTP10`, `/var/opt/CrushFTP11`, `/var/opt/CrushMFT27`, `/app/CrushFTP11` and `/app/CrushMFT27` lead to it, so a volume already mapped at one of them is used where it is. Map only one of these paths; a start refuses two. Map the folders your users' files live in as further volumes and give them to users in the admin pages; they must be writable by uid 99, or by `PUID`.

| Port | Serves |
|---|---|
| 21 | FTP and explicit FTPS |
| 443 | HTTPS |
| 2000-2100 | FTP's passive data connections |
| 2222 | SFTP |
| 8080, 9090 | HTTP |

Change a port in the admin pages, then publish the new one.

## Security

- The image holds no CrushFTP. Each version comes from crushftp.com over HTTPS only, and a start refuses a download whose entries do not match their CRC, whose names could leave the CrushFTP folder, or that holds another version than the one asked for.
- CrushMFT 27 is signed. A start checks the signature chain of its `release.txt` against the vendor's two root keys, which the image carries, then every file's size and SHA-256. CrushMFT's launcher checks the same at every start. CrushFTP 10 and 11 downloads carry no signature.
- The start runs as root only to give the volume to uid 99 and to write the root-only password file, and it follows no link the volume holds while doing so. Downloads, checks and installs run as uid 99, and so does the server, keeping only `CAP_NET_BIND_SERVICE`.
- Java's heap starts with `-XX:-UseBASE64Intrinsics`, as the vendor's own start scripts do, which turns off the code path Java4Shell attacks.
- Every release scans the image with Trivy and fails on a critical vulnerability that already has a fix. The BouncyCastle and Derby jars a CrushFTP 10 volume gets are in the image, so that scan covers them too.

## CrushFTP 10's libraries

CrushFTP 10 is end of life, and its zip ships BouncyCastle 1.80 and Derby 10.12.1.1, which have known vulnerabilities, critical ones among them: CVE-2025-14813 and CVE-2026-8763 in BouncyCastle, CVE-2022-46337 in Derby. At every start of a CrushFTP 10 volume the image puts BouncyCastle 1.87 and Derby 10.17.1.0 in their place in `plugins/lib`, as their publishers release them on Maven Central; the image build checks each against a pinned SHA-256. It never puts one in place of a newer jar, and when an update brings the old ones back, the same start replaces them again. Derby 10.17 comes as three jars, `derby.jar`, `derbyshared.jar` and `derbytools.jar`.

Derby 10.17 opens the statistics and sync databases an older Derby made without changing their format. The databases it makes itself an older Derby cannot open, so a volume that ran CrushFTP 10 under this image keeps Derby 10.17.1.0 after `CRUSHFTP_UPGRADE=11`, in place of the 10.14.2.1 that CrushFTP 11 ships.

CrushFTP 10.8.5's code also asks for BouncyCastle as `bcprov-jdk18on-1.80.jar`, a name its zip does not hold, so a fresh 10.8.5 install logs `BCProxy:Failed to find /bcprov-jdk18on-1.80.jar` and its SFTP server offers no host key. The image adds `plugins/lib/bcprov-jdk18on-1.80-resource.jar`, which holds `plugins/lib/bcprov-jdk18on.jar` under that name, and SFTP and PGP work.

CrushFTP 10's own code stays as it is, and so does the jQuery UI 1.12.1 in its web interface, which has four medium-severity findings. `CRUSHFTP_UPGRADE=11` or `27` moves a volume to a version the vendor still fixes.

## The vendor's images

CrushFTP publishes images of its own: `crushftp/crushmft27`, signed and without a shell, and `crushftp/crushftp11`. This image differs in keeping CrushFTP 10, moving a volume between major versions in place, running as Unraid's `nobody:users`, and having no default password for CrushFTP 11.

## Building and testing

```bash
docker build -t crushftp:dev .
tests/run-tests.sh crushftp:dev
```

The tests run against the vendor's real downloads: a new volume of each version, a volume as the old image left it, an update, both upgrades, and the helper's refusals of altered zips. `ENGINE=podman` runs them under Podman and `SCENARIOS="fresh27 helper"` runs a few.

## License

[MIT](LICENSE).
