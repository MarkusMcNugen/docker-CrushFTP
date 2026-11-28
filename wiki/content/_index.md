---
title: CrushFTP Wiki
toc: false
---

CrushFTP 10 and 11 or CrushMFT 27 in one container. It installs the version you choose into its `/config` volume, moves it to the vendor's newest build at each start after checking the download, and runs it as an unprivileged user with no default password.

{{< cards >}}
  {{< card link="docs/tutorials/" title="Tutorials" subtitle="Your first server: a container, the administrator's password, a user and an SFTP upload." icon="academic-cap" >}}
  {{< card link="docs/how-to/" title="How-to" subtitle="One task per page: Unraid, versions and upgrades, the administrator, hardening, shared folders, updates." icon="cog" >}}
  {{< card link="docs/explanation/" title="Explanation" subtitle="What a start does, and what each security measure protects against." icon="book-open" >}}
  {{< card link="docs/reference/" title="Reference" subtitle="Environment variables, the /config volume, ports, log lines, versions, CrushFTP 10's libraries." icon="document-text" >}}
{{< /cards >}}

## Quick links

- **New here?** [Your First Server](docs/tutorials/first-server/), from an empty folder to a working upload.
- **On Unraid?** [How To Run It On Unraid](docs/how-to/run-on-unraid/).
- **Coming from the old image?** [How To Come From The Old Image](docs/how-to/come-from-the-old-image/).
- **Still on CrushFTP 10 or 11?** [How To Move To A Newer Version](docs/how-to/move-to-a-newer-version/).
- **Something failed?** [How To Fix A Failure](docs/how-to/fix-a-failure/), keyed by the message you see.

## Wiki contents

### Tutorials

1. [Your First Server](docs/tutorials/first-server/) - start the container, sign in with the password it made, add a user and upload a file over SFTP.

### How-to

- [How To Run It On Unraid](docs/how-to/run-on-unraid/) - the template's settings, the Config folder, and what the first start does.
- [How To Choose A Version](docs/how-to/choose-a-version/) - CrushFTP 10 or 11 or CrushMFT 27 for an empty volume, and their licenses.
- [How To Move To A Newer Version](docs/how-to/move-to-a-newer-version/) - `CRUSHFTP_UPGRADE`, what moves along, what is set aside.
- [How To Come From The Old Image](docs/how-to/come-from-the-old-image/) - the mapped path, the one-time password reset, the owner change.
- [How To Set The Administrator](docs/how-to/set-the-administrator/) - a password of your own, a Docker secret, a reset.
- [How To Harden The Container](docs/how-to/harden-the-container/) - capabilities, no new privileges, PUID and PGID.
- [How To Share Host Folders](docs/how-to/share-host-folders/) - volumes for users' files and who must own them.
- [How To Update And Go Back](docs/how-to/update-and-go-back/) - updates at each start, the backups, and restoring one.
- [How To Build And Test](docs/how-to/build-and-test/) - the image from source and the tests against the vendor's downloads.
- [How To Fix A Failure](docs/how-to/fix-a-failure/) - every error and warning the start writes, and what to do.

### Explanation

- [How The Container Works](docs/explanation/how-the-container-works/) - every step of a start, from the volume check to the server.
- [Security Model](docs/explanation/security-model/) - what the image checks, who runs what, and what it leaves to CrushFTP.

### Reference

- [Environment Variables](docs/reference/environment-variables/) - every variable, its default and what it accepts.
- [The /config Volume](docs/reference/config-volume/) - the program, settings and the image's own files in it.
- [Ports](docs/reference/ports/) - what listens where.
- [Log Messages](docs/reference/log-messages/) - every line the start writes.
- [Versions And Updates](docs/reference/versions-and-updates/) - where each version comes from and how a newer build is found.
- [CrushFTP 10's Libraries](docs/reference/crushftp-10-libraries/) - the BouncyCastle and Derby jars put in place of the vulnerable ones.
