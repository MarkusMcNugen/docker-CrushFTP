<div align="center">

<img src="https://raw.githubusercontent.com/MarkusMcNugen/docker-CrushFTP/main/.github/logo.png" alt="CrushFTP logo" width="200"/>

# CrushFTP

**CrushFTP 10 and 11 or CrushMFT 27 in one container, installed into its volume and moved to the vendor's newest build at each start.**

[![Release](https://img.shields.io/github/actions/workflow/status/MarkusMcNugen/docker-CrushFTP/release.yml?label=release&style=flat-square)](https://github.com/MarkusMcNugen/docker-CrushFTP/actions/workflows/release.yml)
[![Docker Hub](https://img.shields.io/docker/v/markusmcnugen/crushftp?sort=semver&label=docker%20hub&style=flat-square)](https://hub.docker.com/r/markusmcnugen/crushftp)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg?style=flat-square)](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/LICENSE)
[![Java 25 | Alpine](https://img.shields.io/badge/Java%2025-Alpine-0D597F.svg?style=flat-square)](https://adoptium.net/)

**[Documentation](https://markusmcnugen.github.io/docker-CrushFTP/)** | [Your First Server](https://markusmcnugen.github.io/docker-CrushFTP/docs/tutorials/first-server/) | [Changelog](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/CHANGELOG.md)

Every download is checked before it is installed, the server runs as an unprivileged user, and there is no default password.

</div>

## Features

- One image for CrushFTP 10 and 11 and CrushMFT 27. An empty volume gets CrushMFT 27 unless `CRUSHFTP_VERSION` names another ([How To Choose A Version](https://markusmcnugen.github.io/docker-CrushFTP/docs/how-to/choose-a-version/)).
- The vendor's newest build of the installed version at each start, downloaded only when it is newer. Never a downgrade, and never another major version unless `CRUSHFTP_UPGRADE` asks for one ([Versions And Updates](https://markusmcnugen.github.io/docker-CrushFTP/docs/reference/versions-and-updates/)).
- Every download checked before anything is installed: HTTPS, every entry's CRC and size, safe file names, and for CrushMFT 27 the vendor's Ed25519 signatures and every file's SHA-256.
- No default password. The first administrator gets a random one in a file only root can read, and the log never shows it ([How To Set The Administrator](https://markusmcnugen.github.io/docker-CrushFTP/docs/how-to/set-the-administrator/)).
- The server runs as uid 99 and gid 100, Unraid's `nobody:users`, keeping only the right to open ports below 1024 ([How To Harden The Container](https://markusmcnugen.github.io/docker-CrushFTP/docs/how-to/harden-the-container/)).
- Java 25, the long-term-support release, at its newest update, which has the fix for Java4Shell (CVE-2026-114938).
- CrushFTP 10's vulnerable BouncyCastle and Derby jars replaced with fixed releases at every start ([CrushFTP 10's Libraries](https://markusmcnugen.github.io/docker-CrushFTP/docs/reference/crushftp-10-libraries/)).
- Volumes from the old image and from the vendor's images work where they are already mapped ([How To Come From The Old Image](https://markusmcnugen.github.io/docker-CrushFTP/docs/how-to/come-from-the-old-image/)).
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

For CrushFTP 11 or 10 add `-e CRUSHFTP_VERSION=11` (or `10`) to the first start. [compose.yaml](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/compose.yaml) is the same with every hardening option the image supports. On Unraid, install CrushFTP from Community Applications ([How To Run It On Unraid](https://markusmcnugen.github.io/docker-CrushFTP/docs/how-to/run-on-unraid/)). [Your First Server](https://markusmcnugen.github.io/docker-CrushFTP/docs/tutorials/first-server/) goes on to a user and an SFTP upload.

## Why this image

CrushFTP publishes images of its own: `crushftp/crushmft27`, signed and without a shell, and `crushftp/crushftp11`. This image differs in keeping CrushFTP 10, moving a volume between major versions in place, running as Unraid's `nobody:users`, and having no default password for CrushFTP 11.

## Versions

| Version | The vendor's status |
|---|---|
| CrushMFT 27 | current |
| CrushFTP 11 | sunset: security fixes only |
| CrushFTP 10 | end of life: no fixes; the image replaces its vulnerable BouncyCastle and Derby jars and warns at every start |

An installed volume keeps its version at every start. `CRUSHFTP_UPGRADE=11` or `27` moves it to a newer one, setting the old program files aside in `backup/image/` ([How To Move To A Newer Version](https://markusmcnugen.github.io/docker-CrushFTP/docs/how-to/move-to-a-newer-version/)). Each version needs a license of its own.

## Settings

`/config` is the volume: the program, its settings, users, jobs, keys and logs ([The /config Volume](https://markusmcnugen.github.io/docker-CrushFTP/docs/reference/config-volume/)). The variables most setups use:

| Variable | Default | Does |
|---|---|---|
| `CRUSHFTP_VERSION` | `27` | the version an empty volume gets: `10`, `11` or `27` |
| `CRUSHFTP_UPGRADE` | | moves an installed volume to a newer major version: `11` or `27` |
| `CRUSHFTP_UPDATES` | `on` | `off` holds the installed build: no look for a newer one at a start |
| `CRUSH_ADMIN_PASSWORD_FILE` | | a file, such as a Docker secret, holding the first administrator's password |
| `PUID`, `PGID` | `99`, `100` | the user and group the server runs as and the volume belongs to |

[Environment Variables](https://markusmcnugen.github.io/docker-CrushFTP/docs/reference/environment-variables/) lists every one, and [Ports](https://markusmcnugen.github.io/docker-CrushFTP/docs/reference/ports/) what listens where.

## Security

- The image holds no CrushFTP. Each version comes from crushftp.com over HTTPS only, and a start refuses a download whose entries do not match their CRC, whose names could leave the CrushFTP folder, or that holds another version than the one asked for.
- CrushMFT 27 is signed. A start checks the signature chain of its `release.txt` against the vendor's two root keys, which the image carries, then every file's size and SHA-256.
- The start runs as root only to give the volume to uid 99 and to write the root-only password file. Downloads, checks and installs run as uid 99, and so does the server, keeping only `CAP_NET_BIND_SERVICE`.
- Every release scans the image with Trivy and fails on a critical vulnerability that already has a fix; the BouncyCastle and Derby jars for CrushFTP 10 are in the image, so the scan covers them too.

[Security Model](https://markusmcnugen.github.io/docker-CrushFTP/docs/explanation/security-model/) explains each measure.

## Repository layout

| Path | Role |
|---|---|
| `Dockerfile` | the image: the Temurin 25 runtime on Alpine, tini, the helper and CrushFTP 10's fixed jars |
| `rootfs/usr/local/bin/entrypoint` | prepares the volume, installs, updates or moves CrushFTP, and starts the server |
| `rootfs/usr/local/bin/healthcheck` | the container health check |
| `helper/CrushImage.java` | reads builds, checks downloads and signatures, installs and stages, makes the administrator |
| `tests/run-tests.sh` | the integration suite, with `tests/make-fixtures.py` and `tests/age-build.py` |
| `wiki/` | the Hugo site with the tutorial, how-to guides, explanations and reference |
| `.github/workflows/` | the tests, the release build and the wiki deployment |
| `compose.yaml` | a hardened deployment example |
| `CHANGELOG.md` | what changed in each version |

## Building and testing

```bash
docker build -t crushftp:dev .
tests/run-tests.sh crushftp:dev                  # ENGINE=podman for Podman
SCENARIOS="fresh27 helper" tests/run-tests.sh crushftp:dev
```

The tests run against the vendor's real downloads: a new volume of each version, a volume as the old image left it, an update, both upgrades, the helper's refusals of altered zips, and the hardened start. [How To Build And Test](https://markusmcnugen.github.io/docker-CrushFTP/docs/how-to/build-and-test/) describes each scenario.

## Platforms

- **Images:** `linux/amd64` and `linux/arm64`, each tested on its own architecture before it is published.
- **Hosts:** the suite passes under Docker on both architectures and under Podman.

## Wiki

The documentation site is at **[markusmcnugen.github.io/docker-CrushFTP](https://markusmcnugen.github.io/docker-CrushFTP/)**, built from [`wiki/`](https://github.com/MarkusMcNugen/docker-CrushFTP/tree/main/wiki) by `.github/workflows/wiki-deploy.yml` on every push to main. It is a Hugo site using the Hextra theme, organized by the Diataxis framework:

- a tutorial that builds a first server, from an empty folder to an SFTP upload;
- ten how-to guides: Unraid, choosing a version, moving to a newer one, coming from the old image, the administrator, hardening, shared folders, updates and going back, building and testing, and fixing failures;
- two explanations: how the container works, and the security model;
- six reference pages: environment variables, the /config volume, ports, log messages, versions and updates, and CrushFTP 10's libraries.

## Credits and influences

- **[CrushFTP](https://www.crushftp.com)** and **CrushMFT** are CrushFTP, LLC's; the image downloads them from the vendor and carries none of their files.
- **[Eclipse Temurin](https://adoptium.net/)** provides Java; **[tini](https://github.com/krallin/tini)** process 1.
- **[Bouncy Castle](https://www.bouncycastle.org)** and **[Apache Derby](https://db.apache.org/derby/)** provide the jars CrushFTP 10 volumes get.
- **[Hextra](https://github.com/imfing/hextra)** is the wiki's theme.

## Use of AI tools

The author used Claude (Anthropic) via the Claude Code CLI for code development assistance, documentation drafting, and test scripting during the preparation of this repository. All design decisions and the final content were determined by the author. The image, the start script, the helper and the documentation were verified by the integration suite against the vendor's real downloads, shellcheck and hadolint, and by sign-ins and SFTP uploads to real servers.

## License

MIT, see [LICENSE](https://github.com/MarkusMcNugen/docker-CrushFTP/blob/main/LICENSE).

## Contributing

Issues and pull requests are welcome at [github.com/MarkusMcNugen/docker-CrushFTP](https://github.com/MarkusMcNugen/docker-CrushFTP). A change to the start script or the helper comes with a check in `tests/run-tests.sh` that fails without it.
