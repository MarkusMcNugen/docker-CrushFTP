---
title: How To Choose A Version
weight: 2
---

`CRUSHFTP_VERSION` chooses what an empty volume gets: `27`, `11` or `10`. It is read only while `/config` holds no program; an installed volume keeps its version whatever the variable says, and the log says so.

| Version | The vendor's status | License |
|---|---|---|
| CrushMFT 27 (`27`, the default) | current | its own; a free one needs an email address |
| CrushFTP 11 (`11`) | sunset: security fixes only | its own |
| CrushFTP 10 (`10`) | end of life: no fixes | its own |

{{< tabs >}}
{{< tab name="Docker" selected=true >}}
```bash
docker run -d --name crushftp -e CRUSHFTP_VERSION=11 \
  -p 2222:2222 -p 8080:8080 -v /srv/crushftp/config:/config markusmcnugen/crushftp:2
```
{{< /tab >}}
{{< tab name="Docker Compose" >}}
```yaml
services:
  crushftp:
    image: markusmcnugen/crushftp:2
    environment:
      CRUSHFTP_VERSION: "11"
```
{{< /tab >}}
{{< /tabs >}}

The first start then logs `an empty volume: installing CrushFTP 11, its newest build`.

## Which to pick

- **CrushMFT 27** for a new server. It is the version the vendor develops, and its releases are signed, which the image checks before installing one ([Security Model](../../explanation/security-model/#signed-releases)).
- **CrushFTP 11** where a license for it already exists, or for a setup that relies on something CrushMFT 27 does not have yet. It still gets the vendor's security fixes.
- **CrushFTP 10** only to keep a setup that cannot move yet. The vendor fixes nothing in it, so the image puts fixed BouncyCastle and Derby jars in place of the vulnerable ones it ships, and warns at every start ([CrushFTP 10's Libraries](../../reference/crushftp-10-libraries/)). Its download has no build page to check first, so each start downloads it, about 93 MB.

A volume moves to a newer version only when you ask with `CRUSHFTP_UPGRADE` ([How To Move To A Newer Version](../move-to-a-newer-version/)).
