---
title: CrushFTP Wiki
toc: false
---

CrushMFT 27 or CrushFTP 11 in one container. It installs the version you choose in its `/config` volume, checks every download, updates to the vendor's newest build at each start, and runs the server as an unprivileged user with no default password.

{{< cards >}}
  {{< card link="docs/tutorials/" title="Tutorials" subtitle="Your first server: a container, the administrator's password, a user and an SFTP upload." icon="academic-cap" >}}
  {{< card link="docs/how-to/" title="How-to" subtitle="One task per page: Unraid, versions and upgrades, the administrator, hardening, shared folders, updates." icon="cog" >}}
  {{< card link="docs/explanation/" title="Explanation" subtitle="What a start does, and what each security measure protects against." icon="book-open" >}}
  {{< card link="docs/reference/" title="Reference" subtitle="Environment variables, the /config volume, ports, log messages, versions, CrushFTP 10's libraries." icon="document-text" >}}
{{< /cards >}}

## Quick links

- **New here?** [Your First Server](docs/tutorials/first-server/), from an empty folder to a working upload.
- **On Unraid?** [How To Run It On Unraid](docs/how-to/run-on-unraid/).
- **Moving from the old image?** [How To Move From The Old Image](docs/how-to/come-from-the-old-image/).
- **Still on CrushFTP 10 or 11?** [How To Move To A Newer Version](docs/how-to/move-to-a-newer-version/).
- **Something failed?** [How To Fix A Failure](docs/how-to/fix-a-failure/), listed by the message you see.

## Wiki contents

### Tutorials

| Page | What it covers |
|---|---|
| [Your First Server](docs/tutorials/first-server/) | Start the container, sign in with the password it created, add a user and upload a file over SFTP. |

### How-to

| Page | What it covers |
|---|---|
| [How To Run It On Unraid](docs/how-to/run-on-unraid/) | The template's settings, the Config folder, and what the first start does. |
| [How To Choose A Version](docs/how-to/choose-a-version/) | CrushMFT 27 or CrushFTP 11 for an empty volume, their licenses, and what still works with CrushFTP 10. |
| [How To Move To A Newer Version](docs/how-to/move-to-a-newer-version/) | `CRUSHFTP_UPGRADE`, what stays in place, and which files are moved into `backup/image/`. |
| [How To Move From The Old Image](docs/how-to/come-from-the-old-image/) | The mapped path, the one-time password reset, and the change of owner. |
| [How To Set The Administrator](docs/how-to/set-the-administrator/) | A password of your own, a Docker secret, and a reset. |
| [How To Harden The Container](docs/how-to/harden-the-container/) | Capabilities, no new privileges, PUID and PGID. |
| [How To Share Host Folders](docs/how-to/share-host-folders/) | Volumes for users' files and who must own them. |
| [How To Update And Go Back](docs/how-to/update-and-go-back/) | Updates at each start, the backups, and restoring one. |
| [How To Build And Test](docs/how-to/build-and-test/) | Building the image from source and testing it against the vendor's downloads. |
| [How To Fix A Failure](docs/how-to/fix-a-failure/) | Every error and warning the start script writes, and what to do. |

### Explanation

| Page | What it covers |
|---|---|
| [How The Container Works](docs/explanation/how-the-container-works/) | Every step of a start, from the volume check to the server. |
| [Security Model](docs/explanation/security-model/) | What the image checks, which user runs each step, and what is left to CrushFTP. |

### Reference

| Page | What it covers |
|---|---|
| [Environment Variables](docs/reference/environment-variables/) | Every variable, its default and the values it accepts. |
| [The /config Volume](docs/reference/config-volume/) | The program, its settings and the image's own files in the volume. |
| [Ports](docs/reference/ports/) | Every port and the service that uses it. |
| [Log Messages](docs/reference/log-messages/) | Every line the start script writes. |
| [Versions And Updates](docs/reference/versions-and-updates/) | Where each version is downloaded from and how a newer build is found. |
| [CrushFTP 10's Libraries](docs/reference/crushftp-10-libraries/) | The BouncyCastle and Derby jars that replace the vulnerable ones. |
