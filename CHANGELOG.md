# Changelog

## 2.1.0

CrushFTP's vendor removed the download of CrushFTP 10, which is at its end of life.

- CrushFTP 10 is no longer downloaded. To install it on an empty volume, put your own copy of `CrushFTP10.zip` in the volume and set `CRUSHFTP_VERSION` to `10`. The image checks the zip and never deletes it. Without the zip, the start stops with an error.
- A volume that already has CrushFTP 10 installed still starts, and gets no more updates. `CRUSHFTP_UPGRADE` still upgrades it to 11 or 27.
- A CrushFTP 10 older than 10.8.5 prints a warning at every start: attackers have taken over servers through a flaw in those versions (CVE-2025-54309), and the image can no longer update them.
- On a volume that has settings but no program files, `CRUSHFTP_UPGRADE` installs the version it is set to. The error message already told you to do this, but the variable had no effect there.
- The start script's messages are reworded in plain language, and the documentation lists the new text. A script that searches the container's log for one of the old messages needs the new one.
- The start script's note about a newer image uses the `latest` tag.
- The banner at start is CrushFTP's logo cropped to its shape, with the lines between the fingers and the thumb at every size, a flat orange, and one console color for each color of the logo.
- The test that CrushMFT 27 leaves Java to the image checks for the line CrushMFT 27.1.0 logs, and is no longer skipped.

## 2.0.4

The image is 2.0.3's, rebuilt; 2.0.3's weekly rebuild of December 14 stopped before publishing.

- The test that CrushMFT 27 leaves Java to the image is skipped, with the reason, while CrushFTP's update feed has no 27 release: CrushMFT's update check then ends before it checks Java. A new test checks that the server is started with the container setting that stops CrushMFT from updating Java.
- The documentation is published at [wiki.variablyconstant.com/docker-crushftp](https://wiki.variablyconstant.com/docker-crushftp/). Every address of the old site at markusmcnugen.github.io/docker-CrushFTP forwards to the same page there, and the README links there.

## 2.0.3

2.0.2's release stopped before its images were published; 2.0.3 includes its changes as well as these.

- The owner of a volume made by the old image is changed to `PUID:PGID` file by file. The old image ran CrushFTP as root, and on Unraid the folder is already owned by `nobody:users`, so a start checked only the folder, left root's files as they were, and the update and the server then failed on them.
- An update that cannot be installed changes nothing, and the installed build starts with a warning that shows the reason; every folder a file goes into is checked before any file is moved. A failed install on a new volume or during an upgrade stops the start.
- The helper reports what failed in a sentence, labeled like the start script's own lines, instead of a Java exception.
- The start script's labels are colored: `warning:` yellow, `error:` red. Setting `NO_COLOR` to any value turns colors off.
- Every boot starts with a banner: CrushFTP's logo in the colors the console supports, its arrows a little lighter for dark consoles, then the image's name and version and its maintainer, and a newer image on Docker Hub if there is one. `IMAGE_BANNER` sets the colors or turns the banner off, and `IMAGE_UPDATE_CHECK=off` skips the check on Docker Hub.
- CrushFTP's own `-A` prints class loader errors that it recovers from; they are shown only when the administrator could not be created.
- On CrushFTP 10 and 11, the BouncyCastle and Derby jars are copied into `plugins/lib` before the administrator is created.

## 2.0.2

- A documentation site at markusmcnugen.github.io/docker-CrushFTP: a first-server tutorial, how-to guides, explanations and reference, built from `wiki/` on every push to main.
- The logo is CrushFTP's current logo, with a transparent background, in the README and the Unraid template.
- The README covers what a reader needs to choose the image and links to the documentation for the rest.
- `CRUSHFTP_UPDATES=off` turns off updates: a start runs the installed build without checking for a newer one. A new volume still gets its first download, and `CRUSHFTP_UPGRADE` still upgrades a volume.

## 2.0.1

- A CrushFTP 10 start prints the end-of-life warning once; 2.0.0 printed it twice at every start after the first.

## 2.0.0

The image is rebuilt from the ground up.

### Versions

- One image for CrushFTP 10 and 11 and CrushMFT 27, none of them included in it. An empty volume gets the version set in `CRUSHFTP_VERSION`, CrushMFT 27 by default; an installed volume stays on its version.
- At each start the installed version is updated to the vendor's newest build: for 11 and 27 when the vendor's build page shows a newer build, for 10 by downloading it and comparing. A download is installed only when the build inside it is newer. Updates to 10 and 11 save the files they replace in a zip in `backup/image/`, and only the 3 newest zips are saved; 27 updates are prepared for CrushMFT's own launcher.
- `CRUSHFTP_UPGRADE=11` or `27` upgrades a volume to a newer major version and moves the old program files into `backup/image/`.
- CrushFTP 10.8.5's zip includes BouncyCastle under a different name than its code loads, so SFTP and PGP could not start. The image adds the jar under the name the code loads.

### Security

- The old image set the administrator's password to the literal text `NOT DISPLAYED!` at every restart after the first. A volume made by the old image gets a new random administrator password once, in `admin-password.txt`, readable by root only, and the password is never reset again.
- No default password: a new volume's first administrator gets a random password in the same file, or the password set in `CRUSH_ADMIN_PASSWORD` or `CRUSH_ADMIN_PASSWORD_FILE`. The password is never passed to CrushFTP on a command line, and the log never shows it.
- Downloads are checked before anything is installed: HTTPS only, the CRC and size of every file in the zip, file names that cannot put a file outside the CrushFTP folder, and the expected version. CrushMFT 27's Ed25519 signature chain is checked against the vendor's root keys, then every file's SHA-256.
- The server runs as uid 99 and gid 100 (`PUID`, `PGID`), with only `CAP_NET_BIND_SERVICE`; the first start makes that user the owner of the volume.
- Java 25.0.5.1 on Alpine, with the fix for Java4Shell (CVE-2026-114938), and `-XX:-UseBASE64Intrinsics` as in the vendor's start scripts.
- CrushFTP 10 volumes get BouncyCastle 1.87 and Derby 10.17.1.0 at every start, in place of the 1.80 and 10.12.1.1 included in its zip (CVE-2025-14813, CVE-2026-8763, CVE-2022-46337), each checked against a pinned SHA-256 when the image is built. A volume that ran 10 still uses Derby 10.17.1.0 after the upgrade to 11, because an older Derby cannot open the databases Derby 10.17 created. A start prints a warning that CrushFTP 10 is end of life.
- Every release build scans the image with Trivy and stops on a critical vulnerability that has a fix.

### Running

- `/config` is the volume. `/var/opt/CrushFTP10` and the vendor's paths are links to it, so existing mappings still work, and the start script stops with an error if two volumes are mapped onto it.
- The image runs tini as process 1, so the signal from `docker stop` is passed to CrushFTP, which finishes its shutdown. A restart from CrushMFT's admin pages restarts the server in the same container.
- The health check requests CrushMFT 27's readiness address, or the sign-in page of CrushFTP 10 and 11.
- `CRUSHFTP_MEMORY` sets Java's heap, which is otherwise half the container's memory.
- Images for amd64 and arm64 on Docker Hub and the GitHub Container Registry, rebuilt every week.
