# Changelog

## 2.0.4

The image is 2.0.3's, rebuilt; 2.0.3's weekly rebuild of December 14 stopped before publishing.

- The test that CrushMFT 27 leaves Java to the image is skipped, with the reason, while CrushFTP's update feed has no 27 release: CrushMFT's update check then ends before it looks at Java. A new test checks that the server is started with the container setting that tells CrushMFT to leave Java alone.
- The documentation is published at [wiki.variablyconstant.com/docker-crushftp](https://wiki.variablyconstant.com/docker-crushftp/). Every address of the old site at markusmcnugen.github.io/docker-CrushFTP forwards to the same page there, and the README links there.

## 2.0.3

2.0.2's release stopped before its images were published; 2.0.3 carries its changes with these.

- A volume the old image made is given to `PUID:PGID` entry by entry. The old image ran CrushFTP as root, and on Unraid the folder already belongs to `nobody:users`, so a start looked only at the folder, left root's files in place, and the update and the server then failed on them.
- An update that cannot be installed changes nothing and the installed build starts, with a warning naming why; every folder a file goes into is checked before any file moves. A failed install on a new volume or a move stops the start.
- The helper says what failed in a sentence, labeled like the start's own lines, rather than as a Java exception.
- The start's labels are colored: `warning:` yellow, `error:` red. `NO_COLOR` set to anything turns colors off.
- Every boot opens with a banner: CrushFTP's logo in the colors the console supports, its arrows lightened a little for dark consoles, then the image's name and version and its maintainer, and a newer image on Docker Hub if one is out. `IMAGE_BANNER` picks the colors or turns it off, and `IMAGE_UPDATE_CHECK=off` skips the question to Docker Hub.
- CrushFTP's own `-A` prints class loader errors it recovers from; they are shown only when the administrator could not be written.
- On CrushFTP 10 and 11, the BouncyCastle and Derby jars are put in place before the administrator is written.

## 2.0.2

- A documentation site at markusmcnugen.github.io/docker-CrushFTP: a first-server tutorial, how-to guides, explanations and reference, built from `wiki/` on every push to main.
- The logo is CrushFTP's current mark, with a transparent background, in the README and the Unraid template.
- The README keeps what a reader decides on and points to the documentation for the rest.
- `CRUSHFTP_UPDATES=off` holds the installed build: a start runs it without looking for a newer one. A new volume still gets its first download, and `CRUSHFTP_UPGRADE` still moves a volume.

## 2.0.1

- A CrushFTP 10 start warns once that 10 is end of life; 2.0.0 warned twice at every start after the first.

## 2.0.0

The image is rebuilt from the ground up.

### Versions

- One image for CrushFTP 10 and 11 and CrushMFT 27, none of them inside it. An empty volume gets the version `CRUSHFTP_VERSION` names, CrushMFT 27 by default; an installed volume keeps its own.
- At each start the installed version moves to the vendor's newest build: for 11 and 27 when the vendor's build page names a newer one, for 10 by downloading it and comparing. A download is installed only when the build inside it is newer. Updates to 10 and 11 zip the files they replace into `backup/image/`, keeping the newest 3; 27 updates are staged for CrushMFT's own launcher.
- `CRUSHFTP_UPGRADE=11` or `27` moves a volume to a newer major version, setting the old program files aside in `backup/image/`.
- CrushFTP 10.8.5's zip ships BouncyCastle under a name its code does not ask for, so SFTP and PGP could not start. The image supplies the jar under the asked name.

### Security

- The old image set the administrator's password to the literal text `NOT DISPLAYED!` at every restart after the first. A volume it made gets a new random administrator password once, in `admin-password.txt`, readable by root only, and is never reset again.
- No default password: a new volume's first administrator gets a random password in the same file, or the one in `CRUSH_ADMIN_PASSWORD` or `CRUSH_ADMIN_PASSWORD_FILE`. The password reaches CrushFTP on no command line, and the log never shows it.
- Downloads are checked before anything is installed: HTTPS only, every entry's CRC and size, file names that cannot leave the CrushFTP folder, and the expected version. CrushMFT 27's Ed25519 signature chain is checked against the vendor's root keys, then every file's SHA-256.
- The server runs as uid 99 and gid 100 (`PUID`, `PGID`), keeping only `CAP_NET_BIND_SERVICE`; the first start gives the volume to that user.
- Java 25.0.5.1 on Alpine, with the fix for Java4Shell (CVE-2026-114938), and `-XX:-UseBASE64Intrinsics` as the vendor's start scripts use.
- CrushFTP 10 volumes get BouncyCastle 1.87 and Derby 10.17.1.0 at every start, in place of the 1.80 and 10.12.1.1 its zip ships (CVE-2025-14813, CVE-2026-8763, CVE-2022-46337), each checked against a pinned SHA-256 when the image is built. A volume that ran 10 keeps Derby 10.17.1.0 after moving to 11, since an older Derby cannot open the databases it made. A start warns that CrushFTP 10 is end of life.
- Every release is scanned with Trivy and fails on a critical vulnerability that has a fix.

### Running

- `/config` is the volume. `/var/opt/CrushFTP10` and the vendor's paths lead to it, so existing mappings keep working, and two mappings onto it are refused.
- tini is process 1, so `docker stop` reaches CrushFTP, which finishes its shutdown. A restart from CrushMFT's admin pages restarts the server in place.
- The health check asks CrushMFT 27's readiness address, or CrushFTP 10 and 11's sign-in page.
- `CRUSHFTP_MEMORY` sets Java's heap, which is otherwise half the container's memory.
- amd64 and arm64 images on Docker Hub and the GitHub Container Registry, rebuilt every week.
