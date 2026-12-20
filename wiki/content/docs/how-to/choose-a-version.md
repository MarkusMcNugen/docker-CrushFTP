---
title: How To Choose A Version
weight: 2
---

`CRUSHFTP_VERSION` sets the version installed on an empty volume: `27`, `11` or `10`. It is used only while `/config` contains no CrushFTP program. On a volume that already has a version installed, the variable is ignored, and the log shows the version the volume stays on.

| Version | The vendor's status | License |
|---|---|---|
| CrushMFT 27 (`27`, the default) | Current | Needs its own license. A free license needs an email address. |
| CrushFTP 11 (`11`) | Sunset: security fixes only. | Needs its own license. |
| CrushFTP 10 (`10`) | End of life: no fixes. | Needs its own license. |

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

The first start then logs `an empty volume: installing CrushFTP 11, its newest build`.

## Which to pick

- **CrushMFT 27** for a new server. It is the version the vendor develops, and its releases are signed; the image checks the signature of each release before installing it ([Security Model](../../explanation/security-model/#signed-releases)).
- **CrushFTP 11** if you already have a license for it, or if your setup needs a feature CrushMFT 27 does not have yet. The vendor still releases security fixes for it.
- **CrushFTP 10** only for a setup that cannot be upgraded yet. The vendor no longer fixes it, so the image replaces its vulnerable BouncyCastle and Derby jars with fixed releases and prints a warning at every start ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)). The vendor publishes no build page for CrushFTP 10 that the image could check first, so each start downloads it again, about 93 MB.

A volume is upgraded to a newer version only when you set `CRUSHFTP_UPGRADE` ([How To Move To A Newer Version](../move-to-a-newer-version/)).
