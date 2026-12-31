---
title: How To Choose A Version
weight: 2
---

`CRUSHFTP_VERSION` sets the version installed on an empty volume: `27` or `11`. `10` works only with your own copy of CrushFTP 10's zip, as described at the end of this page. It is used only while `/config` contains no CrushFTP program. On a volume that already has a version installed, the variable is ignored, and the log shows the version the volume stays on.

| Version | The vendor's status | License |
|---|---|---|
| CrushMFT 27 (`27`, the default) | Current. | Needs its own license. A free license needs an email address. |
| CrushFTP 11 (`11`) | Security fixes only, until December 1, 2028. | Needs its own license. |

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker run -d --name crushftp -e CRUSHFTP_VERSION=11 \
  -p 2222:2222 -p 8080:8080 -v /srv/crushftp/config:/config markusmcnugen/crushftp:latest
```
{{< /tab >}}
{{< tab name="Docker Compose" >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:latest
    environment:
      CRUSHFTP_VERSION: "11"
```
{{< /tab >}}
{{< /tabs >}}

The first start then logs `the volume is empty: installing the newest build of CrushFTP 11`.

## Which to pick

- **CrushMFT 27** for a new server. It is the version the vendor develops, and its releases are signed; the image checks the signature of each release before installing it ([Security Model](../../explanation/security-model/#signed-releases)).
- **CrushFTP 11** if you already have a license for it, or if your setup needs a feature CrushMFT 27 does not have yet. The vendor still releases security fixes for it.

## CrushFTP 10

CrushFTP 10 is at its end of life: it gets no more security fixes, and its vendor removed the download. The image can still install it from your own copy of the zip:

1. Put `CrushFTP10.zip` in the empty folder mapped to `/config`.
2. Set `CRUSHFTP_VERSION` to `10` and start the container.

The image checks the zip and installs it, and never changes or deletes it. Version 10's zip is not signed, so the checks find a damaged or wrong zip, but not one that someone altered. Use a copy of 10.8.5 that was downloaded from the vendor: attackers have taken over servers that ran older versions (CVE-2025-54309).

A volume that already has CrushFTP 10 installed still starts, also without updates. The image replaces its vulnerable BouncyCastle and Derby jars with fixed releases and prints a warning at every start, and a second one if the version is older than 10.8.5 ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)). Keep a copy of the volume, because the program files cannot be downloaded again, and plan the upgrade to CrushMFT 27.

A volume is upgraded to a newer version only when you set `CRUSHFTP_UPGRADE` ([How To Move To A Newer Version](../move-to-a-newer-version/)).
