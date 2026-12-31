---
title: Versions And Updates
weight: 5
---

The image does not contain CrushFTP. CrushMFT 27 and CrushFTP 11 are downloaded from crushftp.com, over HTTPS only, at a volume's first start and whenever a start finds a newer build.

| Version | The vendor's status | How a start checks for a newer build | Download |
|---|---|---|---|
| CrushMFT 27 | Current. | Reads `version27_build.html`. | `early27/CrushMFT27.zip`, only when newer. |
| CrushFTP 11 | Security fixes only, until December 1, 2028. | Reads `version11_build.html`. | `early11/CrushFTP11.zip`, only when newer. |
| CrushFTP 10 | End of life. | No check, because there are no updates. | None: the vendor removed the download. It is installed only from your own copy of the zip. |

The first line of a build page shows the newest build, such as `Version 27.0.0_2374`. A build is newer when its version, then its build number, is higher. A download is installed only when the build read from inside it is newer than the installed build, so an installed build is never replaced with an older one, and another major version is installed only when `CRUSHFTP_UPGRADE` is set.

## The checks on every download

Before anything from a download is installed:

- It was downloaded over HTTPS, redirects included, without stalling for 60 s.
- Every file's CRC-32 and size match what the zip records.
- No file name is absolute, has an empty, `.` or `..` part, or appears twice, so no file can be written outside the CrushFTP folder.
- The zip contains the version that was set, in that version's folder, and the build can be read from its jar.
- CrushMFT 27 only: `release.txt` is signed by a release key, the release key is signed by one of the vendor's two root keys built into the image, and every file in the zip has the size and SHA-256 that `release.txt` lists ([Security Model](../../explanation/security-model/#signed-releases)).

A download that fails a check is deleted, and the installed build starts as it was. The files in your own `CrushFTP10.zip` are checked in the same way, and the zip is never deleted.

## How a build is installed

- **CrushFTP 11**: the files are unpacked next to the folder's contents and moved into place only after all of them are unpacked. On an update, `users/` and the files an owner may have changed are not replaced, and every file that is replaced is first saved in a zip in `backup/image/`. Only the 3 newest zips are saved.
- **CrushMFT 27**: the files are saved in `backup/updates/v<build>/`, and `backup/updates/next` records that build, the same way CrushMFT's own updater prepares an update. When CrushMFT starts, its launcher checks the files against `release.txt` again, installs them in `/config`, and saves the previous version. A version the launcher lists as bad in `backup/updates/bad` is never prepared again. On a new volume the image installs the prepared version itself, so the first administrator can be created before the server's first start.

## The image's own updates

The image is rebuilt every week on the newest Temurin 25 Java runtime and Alpine packages, for amd64 and arm64. Every release build scans the image with Trivy and stops on a critical vulnerability that has a fix.

| Tag | Points to |
|---|---|
| `latest` | The newest release. The documentation and the Unraid template use this tag. |
| `2`, `2.1` | The newest release in that version line. |
| `2.1.0`, any version | That release only. |
