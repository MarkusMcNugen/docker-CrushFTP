# syntax=docker/dockerfile:1

# The helper that reads, checks and installs CrushFTP downloads, compiled
# once on the build machine; its bytecode runs on either architecture.
FROM --platform=$BUILDPLATFORM eclipse-temurin:25-jdk-alpine@sha256:22edbb1021420ae6e248519d1af07577742314d67d4c60fcbb2e285b7e47fa78 AS helper
WORKDIR /src
COPY helper/CrushImage.java ./
RUN javac --release 25 -Xlint:all -Werror -d /out CrushImage.java

# BouncyCastle 1.87 and Derby 10.17.1.0 from Maven Central, or from Google's
# mirror of it when Maven Central refuses, each checked against its pinned
# SHA-256. A start puts them in place of the older copies in a CrushFTP 10
# folder's plugins/lib.
FROM --platform=$BUILDPLATFORM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89 AS libraries
WORKDIR /out
RUN apk add --no-cache curl \
 && fetch() { \
        curl -fsSLO --proto =https --proto-redir =https "https://repo1.maven.org/maven2/$1" \
     || curl -fsSLO --proto =https --proto-redir =https "https://maven-central.storage-download.googleapis.com/maven2/$1"; \
    } \
 && fetch org/bouncycastle/bcprov-jdk18on/1.87/bcprov-jdk18on-1.87.jar \
 && fetch org/bouncycastle/bcpkix-jdk18on/1.87/bcpkix-jdk18on-1.87.jar \
 && fetch org/apache/derby/derby/10.17.1.0/derby-10.17.1.0.jar \
 && fetch org/apache/derby/derbyshared/10.17.1.0/derbyshared-10.17.1.0.jar \
 && fetch org/apache/derby/derbytools/10.17.1.0/derbytools-10.17.1.0.jar \
 && printf '%s  %s\n' \
        12d2d3dd82a9ec15e92ec7c7943ee64f6097c6dc12c07e984f1693b77565b9aa bcprov-jdk18on-1.87.jar \
        a44be2660d72ed88673372b8cc2d53a25a5aaf27122fb803ed93f07147536aa1 bcpkix-jdk18on-1.87.jar \
        764e4c133f860a8876e835ef2306efecad27a742d27f05bc4bce669432c6b397 derby-10.17.1.0.jar \
        fb68bab30785375c1f8cb5e9583b349750f8904d6f7ee15ce8e1c30b6be30ef4 derbyshared-10.17.1.0.jar \
        c1e24e47d944a7c4c6fa88ad1a0989d7cf37e4108dc2fbde8cb07e758087996e derbytools-10.17.1.0.jar \
        >/tmp/sha256sums \
 && sha256sum -c /tmp/sha256sums

# Java 25, the long-term-support release, at its newest update. Dependabot
# moves the digest, and the weekly CI build takes Alpine's security fixes.
FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89

LABEL org.opencontainers.image.title="crushftp" \
      org.opencontainers.image.description="CrushFTP 10 and 11 and CrushMFT 27, installed into the volume and updated from the vendor at each start" \
      org.opencontainers.image.source="https://github.com/MarkusMcNugen/docker-CrushFTP" \
      org.opencontainers.image.licenses="MIT"

# The server runs as crushftp, uid 99 in the group users (100), unless PUID
# and PGID say otherwise. /config is the one program folder; the paths that
# CrushFTP installs and images have used are links to it.
RUN apk upgrade --no-cache \
 && apk add --no-cache curl setpriv tini \
 && adduser -D -H -u 99 -G users -h /config -s /sbin/nologin -g CrushFTP crushftp \
 && mkdir -p /config /var/opt /app \
 && ln -s /config /var/opt/CrushFTP10 \
 && ln -s /config /var/opt/CrushFTP11 \
 && ln -s /config /var/opt/CrushMFT27 \
 && ln -s /config /app/CrushFTP11 \
 && ln -s /config /app/CrushMFT27

COPY rootfs/ /
COPY --from=helper /out/ /usr/local/lib/crushftp-image/
COPY --from=libraries /out/ /usr/local/lib/crushftp-image/libraries/

# The release passes its tag as IMAGE_VERSION, which the boot banner shows.
ARG IMAGE_VERSION=dev

# Build contexts from Windows carry no Unix modes, so every mode is set here.
RUN chmod 0755 /usr/local/bin/entrypoint /usr/local/bin/healthcheck /usr/local/lib/crushftp-image \
        /usr/local/share/crushftp-image \
 && chmod 0644 /usr/local/lib/crushftp-image/*.class /usr/local/share/crushftp-image/* \
 && printf '%s\n' "$IMAGE_VERSION" >/usr/local/lib/crushftp-image/version \
 && java -cp /usr/local/lib/crushftp-image CrushImage newer 1.0.0_1 1.0.0_0

ENV PUID=99 \
    PGID=100 \
    CRUSH_ADMIN_USER=crushadmin \
    CRUSH_ADMIN_PROTOCOL=http \
    CRUSH_ADMIN_PORT=8080

VOLUME ["/config"]
EXPOSE 21 443 2000-2100 2222 8080 9090

HEALTHCHECK --interval=30s --timeout=10s --start-period=5m --retries=3 \
    CMD ["/usr/local/bin/healthcheck"]

ENTRYPOINT ["/sbin/tini", "--", "/usr/local/bin/entrypoint"]
