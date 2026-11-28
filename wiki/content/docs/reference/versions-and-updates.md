---
title: Versions And Updates
weight: 5
---

The image holds no CrushFTP. Each version comes from crushftp.com, over HTTPS only, at a volume's first start and whenever a start finds a newer build.

| Version | The vendor's status | How a start looks for a newer build | Download |
|---|---|---|---|
| CrushMFT 27 | current | reads `version27_build.html` (about 11 kB) | `early27/CrushMFT27.zip`, about 34 MB, only when newer |
| CrushFTP 11 | sunset: security fixes only | reads `version11_build.html` (about 62 kB) | `early11/CrushFTP11.zip`, about 77 MB, only when newer |
| CrushFTP 10 | end of life | downloads the zip, since the vendor publishes no build page for 10 | `early10/CrushFTP10.zip`, about 93 MB, at every start |

A build page's first line names the newest build, such as `Version 27.0.0_2374`. A build is newer when its version, then its build number, is higher; a download is installed only when the build read from inside it is newer than the installed one, so nothing is ever downgraded, and only `CRUSHFTP_UPGRADE` brings another major version.

## The checks on every download

Before anything from a download is installed:

- It came over HTTPS, redirects included, without stalling for 60 s.
- Every entry's CRC-32 and size match what the zip records.
- No name is absolute, has an empty, `.` or `..` part, or appears twice, so no file can land outside the CrushFTP folder.
- The zip holds the version asked for, in its own folder, and the build read from its jar.
- CrushMFT 27 only: `release.txt` is signed by a release key, the release key by one of the vendor's two root keys that the image carries, and every file in the zip has the size and SHA-256 that `release.txt` lists ([Security Model](../../explanation/security-model/#signed-releases)).

A refused download is deleted and the installed build starts as it was.

## How a build is installed

- **CrushFTP 10 and 11**: the files are unpacked beside the folder's contents and moved into place only once all are unpacked. On an update, `users/` and the files an owner may have changed stay as they are, and every replaced file goes first into a zip in `backup/image/`; the newest 3 such zips are kept.
- **CrushMFT 27**: the files are staged in `backup/updates/v<build>/` with `backup/updates/next` naming it, the way CrushMFT's own updater stages them. CrushMFT's launcher checks the staged files against `release.txt` again as it starts, puts them at the top, and keeps the version before; a version it marks bad in `backup/updates/bad` is never staged again. On a new volume the image places the staged version itself, so the first administrator can be made before the server first starts.

## The image's own updates

The image is rebuilt every week on the newest Temurin 25 Java runtime and Alpine packages, for amd64 and arm64. Every release is scanned with Trivy and fails on a critical vulnerability that already has a fix.

| Tag | Moves to |
|---|---|
| `2.0.1`, a version | that release only |
| `2.0`, `2` | the newest release of that line |
| `latest` | the newest release |
