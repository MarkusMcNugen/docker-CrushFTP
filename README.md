<div align="center">

<img src="https://raw.githubusercontent.com/MarkusMcNugen/docker-CrushFTP/main/.github/logo.png" alt="CrushFTP logo" width="200"/>

# CrushFTP

**CrushMFT 27 or CrushFTP 11 in one container, installed in its volume and updated to the vendor's newest build each time it starts.**

[![Release](https://img.shields.io/github/actions/workflow/status/MarkusMcNugen/docker-CrushFTP/release.yml?label=release&style=flat-square)](https://github.com/MarkusMcNugen/docker-CrushFTP/actions/workflows/release.yml)
[![Docker Hub](https://img.shields.io/docker/v/markusmcnugen/crushftp?sort=semver&label=docker%20hub&style=flat-square)](https://hub.docker.com/r/markusmcnugen/crushftp)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg?style=flat-square)](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/LICENSE)
[![Java 25 | Alpine](https://img.shields.io/badge/Java%2025-Alpine-0D597F.svg?style=flat-square)](https://adoptium.net/)

**[Documentation](https://wiki.variablyconstant.com/docker-crushftp/)** | [Your First Server](https://wiki.variablyconstant.com/docker-crushftp/tutorial/first-server/) | [Changelog](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/CHANGELOG.md)

Every download is checked before it is installed, the server runs as an unprivileged user, and there is no default password.

</div>

## Features

- One image for CrushMFT 27 and CrushFTP 11. An empty volume gets CrushMFT 27; set `CRUSHFTP_VERSION` to `11` to install CrushFTP 11 instead ([How To Choose A Version](https://wiki.variablyconstant.com/docker-crushftp/how-to/choose-a-version/)).
- A volume that already has CrushFTP 10 installed still starts, and `CRUSHFTP_UPGRADE` upgrades it to 11 or 27. A new CrushFTP 10 volume needs your own copy of `CrushFTP10.zip`, because its vendor removed the download.
- Each start installs the vendor's newest build of the installed version, downloading it only when it is newer. A build is never replaced with an older one, and the volume changes to another major version only when `CRUSHFTP_UPGRADE` is set to `11` or `27` ([Versions And Updates](https://wiki.variablyconstant.com/docker-crushftp/reference/versions-and-updates/)).
- Every download is checked before anything is installed: HTTPS only, the CRC and size of every file in the zip, safe file names, and for CrushMFT 27 the vendor's Ed25519 signatures and every file's SHA-256.
- No default password. The first administrator gets a random password in a file only root can read, and the log never shows it ([How To Set The Administrator](https://wiki.variablyconstant.com/docker-crushftp/how-to/set-the-administrator/)).
- The server runs as uid 99 and gid 100, Unraid's `nobody:users`, with one Linux capability: opening ports below 1024 ([How To Harden The Container](https://wiki.variablyconstant.com/docker-crushftp/how-to/harden-the-container/)).
- Java 25, the long-term-support release, at its newest update, which has the fix for Java4Shell (CVE-2026-114938).
- CrushFTP 10's vulnerable BouncyCastle and Derby jars are replaced with fixed releases at every start ([CrushFTP 10's Libraries](https://wiki.variablyconstant.com/docker-crushftp/reference/crushftp-10-libraries/)).
- Volumes made by the old image or by the vendor's images work at the paths they are already mapped to ([How To Move From The Old Image](https://wiki.variablyconstant.com/docker-crushftp/how-to/come-from-the-old-image/)).
- Rebuilt every week for amd64 and arm64.

## Quick start

```bash
docker run -d --name crushftp --restart unless-stopped \
  -p 21:21 -p 443:443 -p 2000-2100:2000-2100 -p 2222:2222 -p 8080:8080 -p 9090:9090 \
  -v /srv/crushftp:/config \
  markusmcnugen/crushftp:latest
docker exec crushftp cat /config/admin-password.txt
```

The first start downloads CrushMFT 27 (about 42 MB), checks it, and creates the administrator `crushadmin`. The second command prints its password. Sign in at `http://<host>:8080/`, change the password, and delete the file. CrushMFT 27 lets users sign in only after a license is entered in its admin pages; the free license needs an email address.

For CrushFTP 11, add `-e CRUSHFTP_VERSION=11` to the first start. [compose.yaml](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/compose.yaml) is the same setup with every hardening option the image supports. On Unraid, install CrushFTP from Community Applications ([How To Run It On Unraid](https://wiki.variablyconstant.com/docker-crushftp/how-to/run-on-unraid/)). [Your First Server](https://wiki.variablyconstant.com/docker-crushftp/tutorial/first-server/) continues with adding a user and uploading a file over SFTP.

## Why this image

CrushFTP publishes images of its own: `crushftp/crushmft27`, signed and without a shell, and `crushftp/crushftp11`. This image also starts existing CrushFTP 10 volumes, upgrades a volume to a newer major version in place, runs as Unraid's `nobody:users`, and has no default password for CrushFTP 11.

## Versions

| Version | The vendor's status |
|---|---|
| CrushMFT 27 | Current. |
| CrushFTP 11 | Security fixes only, until December 1, 2028. |
| CrushFTP 10 | End of life, and the download is removed. An installed CrushFTP 10 still starts, and a new one is installed only from your own copy of the zip. It gets no updates. The image replaces its vulnerable BouncyCastle and Derby jars and prints a warning at every start. |

Once a version is installed, the volume stays on it at every start. Setting `CRUSHFTP_UPGRADE` to `11` or `27` upgrades it to that version and moves the old program files into `backup/image/` ([How To Move To A Newer Version](https://wiki.variablyconstant.com/docker-crushftp/how-to/move-to-a-newer-version/)). Each version needs its own license.

## Settings

`/config` is the volume. It contains the program, its settings, users, jobs, keys and logs ([The /config Volume](https://wiki.variablyconstant.com/docker-crushftp/reference/config-volume/)). The variables most setups use:

| Variable | Default | What it sets |
|---|---|---|
| `CRUSHFTP_VERSION` | `27` | The version installed on an empty volume: `27`, `11`, or `10` from your own copy of its zip. |
| `CRUSHFTP_UPGRADE` | | Upgrades an installed volume to a newer major version: `11` or `27`. |
| `CRUSHFTP_UPDATES` | `on` | Set to `off` to turn off the check for a newer build at start, so the installed build is not updated. |
| `CRUSH_ADMIN_PASSWORD_FILE` | | A file, such as a Docker secret, that contains the first administrator's password. |
| `PUID`, `PGID` | `99`, `100` | The user and group that the server runs as and that own the volume. |

[Environment Variables](https://wiki.variablyconstant.com/docker-crushftp/reference/environment-variables/) lists every variable, and [Ports](https://wiki.variablyconstant.com/docker-crushftp/reference/ports/) lists every port and the service that uses it.

## Security

- The image does not contain CrushFTP. Each version is downloaded from crushftp.com over HTTPS only. A download is not installed if a file in it does not match its CRC, if a file name would put the file outside the CrushFTP folder, or if it contains a different version than the one set.
- CrushMFT 27 is signed. At each start the container checks the signature chain of its `release.txt` against the vendor's two root keys, which are built into the image, then checks every file's size and SHA-256.
- The start script runs as root only to make uid 99 the owner of the volume and to write the password file that only root can read. Downloads, checks and installs run as uid 99, and so does the server, with only the `CAP_NET_BIND_SERVICE` capability.
- Every release build scans the image with Trivy and stops on a critical vulnerability that has a fix. The BouncyCastle and Derby jars for CrushFTP 10 are in the image, so the scan covers them too.

[Security Model](https://wiki.variablyconstant.com/docker-crushftp/explanation/security-model/) explains each measure.

## Repository layout

| Path | Contents |
|---|---|
| `Dockerfile` | The image: the Temurin 25 runtime on Alpine, tini, the helper and CrushFTP 10's fixed jars. |
| `rootfs/usr/local/bin/entrypoint` | The start script. It prepares the volume, installs, updates or upgrades CrushFTP, and starts the server. |
| `rootfs/usr/local/bin/healthcheck` | The container health check. |
| `helper/CrushImage.java` | The helper. It finds a download's build, checks downloads and signatures, installs CrushFTP and creates the administrator. |
| `tests/run-tests.sh` | The integration suite, with `tests/make-fixtures.py` and `tests/age-build.py`. |
| `wiki/` | The wiki's pages, in `wiki/content/`, and the redirects from the wiki's old address. |
| `.github/workflows/` | The tests, the release build and the deployment of the redirects. |
| `compose.yaml` | A hardened deployment example. |
| `CHANGELOG.md` | What changed in each version. |

## Building and testing

```bash
docker build -t crushftp:dev .
tests/run-tests.sh crushftp:dev                  # ENGINE=podman for Podman
SCENARIOS="fresh27 helper" tests/run-tests.sh crushftp:dev
```

The tests run against the vendor's real downloads: a new volume of each version, a volume made by the old image, an update, both upgrades, the helper rejecting altered zips, and the hardened start. [How To Build And Test](https://wiki.variablyconstant.com/docker-crushftp/how-to/build-and-test/) describes each scenario.

## Platforms

- **Images:** `linux/amd64` and `linux/arm64`, each tested on its own architecture before it is published.
- **Hosts:** the suite passes under Docker on both architectures and under Podman.

## Wiki

The documentation is at **[wiki.variablyconstant.com/docker-crushftp](https://wiki.variablyconstant.com/docker-crushftp/)**, built from the pages in [`wiki/`](https://github.com/MarkusMcNugen/docker-CrushFTP/tree/main/wiki) and organized by the Diataxis framework:

- A tutorial that builds a first server, from an empty folder to an SFTP upload.
- Ten how-to guides: Unraid, choosing a version, moving to a newer version, moving from the old image, the administrator, hardening, shared folders, updates and going back, building and testing, and fixing failures.
- Two explanations: how the container works, and the security model.
- Six reference pages: environment variables, the /config volume, ports, log messages, versions and updates, and CrushFTP 10's libraries.

## Credits and influences

- **[CrushFTP](https://www.crushftp.com)** and **CrushMFT** are products of CrushFTP, LLC; the image downloads them from the vendor and contains none of their files.
- **[Eclipse Temurin](https://adoptium.net/)** provides Java, and **[tini](https://github.com/krallin/tini)** runs as process 1.
- **[Bouncy Castle](https://www.bouncycastle.org)** and **[Apache Derby](https://db.apache.org/derby/)** provide the replacement jars for CrushFTP 10.

## Use of AI tools

The author used Claude (Anthropic) via the Claude Code CLI for code development assistance, documentation drafting, and test scripting during the preparation of this repository. All design decisions and the final content were determined by the author. The image, the start script, the helper and the documentation were verified by the integration suite against the vendor's real downloads, shellcheck and hadolint, and by sign-ins and SFTP uploads to real servers.

## License

MIT, see [LICENSE](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/LICENSE).

## Contributing

Issues and pull requests are welcome at [github.com/MarkusMcNugen/docker-CrushFTP](https://github.com/MarkusMcNugen/docker-CrushFTP). A change to the start script or the helper should include a check in `tests/run-tests.sh` that fails without the change.
