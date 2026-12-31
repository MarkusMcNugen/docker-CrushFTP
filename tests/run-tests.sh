#!/usr/bin/env bash
# Integration tests for the CrushFTP image, against the vendor's real
# downloads. Each scenario starts containers on volume folders of its own
# and checks the start's log, the volume, the processes and the services.
#
#   tests/run-tests.sh [image]
#   SCENARIOS="helper fresh27" tests/run-tests.sh [image]
#
# Without an image argument, the image is built from the repository first.
# ENGINE sets the container engine (default: docker, else podman).
# SCENARIOS sets which scenarios run (default: all of them, in order).
# CRUSHFTP10_ZIP is the path of CrushFTP 10's zip, which the vendor no
# longer offers; the checks that need CrushFTP 10 are skipped without it.
# Exits non-zero when any check fails.
#
# Checks are single-quoted strings handed to eval, so they expand after
# capture has filled OUT and RC, and the variables they read look unused
# to shellcheck.
# shellcheck disable=SC2016,SC2034

set -uo pipefail

cd "$(dirname "$0")/.." || exit 2

ENGINE=${ENGINE:-$(command -v docker || command -v podman)}
IMAGE=${1:-}
RUN_ID=crushftp-test-$$
CLIENT=$RUN_ID-client
WORK=$(mktemp -d)
HELPER=(-cp /usr/local/lib/crushftp-image CrushImage)
ALL_SCENARIOS=(helper fresh27 fresh11 own10 legacy update upgrade volumes hardened)
PASSED=0
FAILED=0
FAILURES=()
SKIPPED=0
SKIPS=()
OUT=""
RC=0

engine() { "$ENGINE" "$@"; }

die() {
    printf 'setup failed: %s\n' "$*" >&2
    exit 2
}

pass() {
    PASSED=$((PASSED + 1))
    printf 'ok      %s\n' "$1"
}

fail() {
    FAILED=$((FAILED + 1))
    FAILURES+=("$1")
    printf 'not ok  %s\n' "$1"
    # The end of the output, where an error says what failed.
    if [[ -n ${2:-} ]]; then printf '%s\n' "$2" | sed 's/^/        | /' | tail -20; fi
}

# skip <name> <reason>: a check that cannot run here. It neither passes nor
# fails, and the summary lists it with the reason.
skip() {
    SKIPPED=$((SKIPPED + 1))
    SKIPS+=("$1 ($2)")
    printf 'skip    %s: %s\n' "$1" "$2"
}

# capture <command...>: runs the command, keeping its combined output in
# OUT and its exit status in RC.
capture() {
    OUT=$("$@" 2>&1) && RC=0 || RC=$?
}

expect() {
    local name=$1
    shift
    if "$@"; then pass "$name"; else fail "$name" "$OUT"; fi
}

has() { grep -qF -- "$1" <<<"$OUT"; }
lacks() { ! grep -qF -- "$1" <<<"$OUT"; }
count() { grep -cF -- "$1" <<<"$OUT"; }

cleanup() {
    local -a ids=()
    mapfile -t ids < <(engine ps -aq --filter "name=$RUN_ID")
    ((${#ids[@]})) && engine rm -f "${ids[@]}" >/dev/null 2>&1
    engine rmi -f "$CLIENT" >/dev/null 2>&1
    # The containers write into $WORK as uid 99 and as root, so the tree is
    # emptied from inside a container.
    engine run --rm -v "$WORK:/w" --entrypoint find "$IMAGE" /w -mindepth 1 -delete >/dev/null 2>&1
    rm -rf "$WORK"
}
trap cleanup EXIT

# start <name> [engine run options...]: a detached server container.
start() {
    local name=$RUN_ID-$1
    shift
    engine rm -f "$name" >/dev/null 2>&1
    engine run -d --name "$name" "$@" "$IMAGE" >/dev/null
}

stop() { engine stop -t 120 "$RUN_ID-$1" >/dev/null; }
logs() { engine logs "$RUN_ID-$1" 2>&1; }
inside() {
    local name=$RUN_ID-$1
    shift
    engine exec "$name" "$@"
}

# ready <name>: waits until the image's health check passes, for up to the
# image's 5 minute start period; fails at once when the container stops.
ready() {
    local name=$RUN_ID-$1 i
    for ((i = 0; i < 150; i++)); do
        [[ $(engine inspect -f '{{.State.Running}}' "$name" 2>/dev/null) == true ]] || return 1
        engine exec "$name" /usr/local/bin/healthcheck >/dev/null 2>&1 && return 0
        sleep 2
    done
    return 1
}

# logged <name> <text>: waits up to 60 s until the container's log contains
# the text, since the server writes some lines after its health check passes;
# OUT contains the log.
logged() {
    local i
    for ((i = 0; i < 60; i++)); do
        capture logs "$1"
        has "$2" && return 0
        sleep 1
    done
    return 1
}

started() {
    if ready "$1"; then
        return 0
    fi
    capture logs "$1"
    fail "$2" "$OUT"
    return 1
}

fetch_zip() {
    local major=$1 file
    case $major in
        11) file=CrushFTP11.zip ;;
        27) file=CrushMFT27.zip ;;
    esac
    mkdir -p "$WORK/zips"
    [[ -s $WORK/zips/$file ]] && return 0
    curl -fsSL -o "$WORK/zips/$file" "https://www.crushftp.com/early$major/$file" || die "the vendor's $file could not be downloaded"
}

# have_ten <scenario>: returns 0 when CRUSHFTP10_ZIP is set to a file.
# Without it, the summary lists the scenario as skipped.
have_ten() {
    if [[ -z ${CRUSHFTP10_ZIP:-} ]]; then
        skip "$1: the checks that need CrushFTP 10" "CRUSHFTP10_ZIP is not set, and the vendor has removed CrushFTP 10's download"
        return 1
    fi
    [[ -s $CRUSHFTP10_ZIP ]] || die "CRUSHFTP10_ZIP is set to $CRUSHFTP10_ZIP, and that file is missing or empty"
}

# ten <volume> <password>: unzips CrushFTP 10 into the volume as root, as
# the old image did, and makes the administrator crushadmin.
ten() {
    engine run --rm -v "$1:/old" -v "$CRUSHFTP10_ZIP:/CrushFTP10.zip:ro" -e PASSWORD="$2" --entrypoint sh "$IMAGE" -c '
        cd /tmp && unzip -q /CrushFTP10.zip && cp -a CrushFTP10/. /old/ && cd /old &&
        java -jar CrushFTP.jar -a crushadmin "$PASSWORD" >/dev/null' || die "the CrushFTP 10 volume could not be made"
}

# owned_by_nobody <volume>: Unraid makes an appdata folder as nobody:users,
# so the folder is 99:100 and only its contents are root's.
owned_by_nobody() {
    engine run --rm -v "$1:/v" --entrypoint chown "$IMAGE" 99:100 /v || die "the volume's owner could not be changed to 99:100"
}

helper() { capture engine run --rm -v "$WORK:/w:ro" --entrypoint java "$IMAGE" "${HELPER[@]}" "$@"; }

# web_sign_in <name> <password source>: signs in as crushadmin over the web
# interface from inside the container, with the password in admin-password.txt
# or the one given.
web_sign_in() {
    local name=$1
    if [[ $# -gt 1 ]]; then
        capture inside "$name" sh -c 'curl -s -X POST -d command=login --data-urlencode username=crushadmin \
            --data-urlencode "password=$1" http://127.0.0.1:8080/WebInterface/function/' sh "$2"
    else
        capture inside "$name" sh -c 'p=$(cat /config/admin-password.txt); curl -s -X POST -d command=login \
            --data-urlencode username=crushadmin --data-urlencode "password=$p" http://127.0.0.1:8080/WebInterface/function/'
    fi
}

# sftp_upload <name>: makes an ordinary user with the product's own -u and
# uploads a file as that user from a client container in the server's network.
sftp_upload() {
    local name=$1 password jar=CrushFTP.jar
    password=Probe-$RANDOM$RANDOM$RANDOM
    inside "$name" test -f /config/CrushMFT.jar && jar=CrushMFT.jar
    inside "$name" setpriv --reuid=99 --regid=100 --clear-groups mkdir -p /config/probe-home
    engine exec -w /config "$RUN_ID-$name" setpriv --reuid=99 --regid=100 --clear-groups \
        java -jar "$jar" -u prober "$password" /config/probe-home/ FULL "" "" "" >/dev/null 2>&1
    printf 'put /etc/hostname uploaded.txt\nls -l\nbye\n' >"$WORK/batch"
    # SFTP serves after HTTP: a new volume first makes its SSH host keys,
    # and the port resets connections until then, so the wait is for a host
    # key, not an open port. CrushFTP never bans 127.0.0.1 (never_ban).
    capture env SSHPASS="$password" "$ENGINE" run --rm -e SSHPASS --network "container:$RUN_ID-$name" \
        -v "$WORK/batch:/batch:ro" "$CLIENT" sh -c '
            for _ in $(seq 1 120); do
                ssh-keyscan -T 5 -p 2222 127.0.0.1 2>/dev/null | grep -q . && break
                sleep 1
            done
            sshpass -e sftp -o BatchMode=no -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null \
                -P 2222 -b /batch prober@127.0.0.1'
}

# booted <name> <database>: waits up to 60 s for db.lck, which is in a
# database's folder while the running server has that database open; on
# failure OUT contains the folder's listing.
booted() {
    local i
    for ((i = 0; i < 60; i++)); do
        inside "$1" test -f "/config/$2/db.lck" && return 0
        sleep 1
    done
    capture inside "$1" ls -la "/config/$2"
    return 1
}

# derby_version <volume> <database>: runs Derby's ij, as uid 99 on the
# stopped volume, to read the version of the database's format; OUT contains
# ij's output, a line such as "10.17".
derby_version() {
    capture engine run --rm -i --user 99:100 -w /tmp -v "$1:/config" --entrypoint java "$IMAGE" \
        -cp /config/plugins/lib/derby.jar:/config/plugins/lib/derbyshared.jar:/config/plugins/lib/derbytools.jar \
        "-Dij.connection.db=jdbc:derby:/config/$2" org.apache.derby.tools.ij \
        <<<"VALUES SYSCS_UTIL.SYSCS_GET_DATABASE_PROPERTY('DataDictionaryVersion');"
}

build_client() {
    printf 'FROM alpine:latest\nRUN apk add --no-cache openssh-client sshpass\n' |
        engine build -q -t "$CLIENT" - >/dev/null || die "the sftp client image could not be built"
}

scenario_helper() {
    fetch_zip 11
    fetch_zip 27
    python3 tests/make-fixtures.py "$WORK/zips/CrushFTP11.zip" "$WORK/zips/CrushMFT27.zip" "$WORK/fixtures" >/dev/null ||
        die "the fixtures could not be written"

    helper check /w/zips/CrushMFT27.zip 27
    expect "helper: the vendor's 27 zip passes its signature and file checks" eval '((RC == 0)) && has "27 27."'
    helper check /w/fixtures/27-file-changed.zip 27
    expect "helper: a 27 file changed after signing is refused" eval '((RC == 2)) && has "is not the file listed in release.txt"'
    helper check /w/fixtures/27-release-changed.zip 27
    expect "helper: a release.txt changed after signing is refused" eval '((RC == 2)) && has "did not sign release.txt"'
    helper check /w/fixtures/27-root-unknown.zip 27
    expect "helper: a release signed under an unknown root is refused" eval '((RC == 2)) && has "which is not one of the roots in this image"'

    helper check /w/zips/CrushFTP11.zip 11
    expect "helper: the vendor's 11 zip passes its checks" eval '((RC == 0)) && has "11 11."'
    helper check /w/zips/CrushFTP11.zip 10
    expect "helper: an 11 zip is refused as a 10 one" eval '((RC == 2)) && has "outside CrushFTP10/"'
    helper check /w/fixtures/11-escape.zip 11
    expect "helper: a name with a .. part is refused" eval '((RC == 2)) && has "an empty, . or .. part"'
    helper check /w/fixtures/11-absolute.zip 11
    expect "helper: an absolute name is refused" eval '((RC == 2)) && has "a name that is not allowed"'
    helper check /w/fixtures/11-twice.zip 11
    expect "helper: a name listed twice is refused" eval '((RC == 2)) && has "twice"'
    helper check /w/fixtures/11-truncated.zip 11
    expect "helper: a cut-off zip is refused" eval '((RC == 2))'
    helper check /w/fixtures/11-bad-crc.zip 11
    expect "helper: an entry that does not match its CRC is refused" eval '((RC == 2)) && has "does not match its CRC"'

    helper newer 11.5.5_10 11.5.5_9
    expect "helper: builds compare as numbers" eval '((RC == 0))'
    helper newer 11.5.5_9 11.5.5_10
    expect "helper: an older build is not newer" eval '((RC == 1))'
    helper newer 11.5.10_1 11.5.9_99
    expect "helper: a newer patch beats a higher build number" eval '((RC == 0))'
}

# fresh <major> <name>: a new volume, its restart and its stop.
fresh() {
    local major=$1 name=$2 product volume=$WORK/$2 before
    mkdir -p "$volume"
    case $major in
        11) product="CrushFTP 11" ;;
        27) product="CrushMFT 27" ;;
    esac
    if [[ $major == 27 ]]; then
        start "$name" -v "$volume:/config"
    else
        start "$name" -v "$volume:/config" -e CRUSHFTP_VERSION="$major"
    fi
    started "$name" "$major: a new volume starts" || return

    capture logs "$name"
    expect "$major: a new volume gets $product" has "the volume is empty: installing the newest build of $product"
    expect "$major: the download is checked" has "the download contains $product"
    expect "$major: the first administrator is made" has "the first administrator of a new volume"
    local password
    password=$(inside "$name" cat /config/admin-password.txt)
    expect "$major: the log never shows the password" eval '[[ ${#password} -eq 24 ]] && lacks "$password"'
    capture inside "$name" stat -c '%u:%g %a' /config/admin-password.txt
    expect "$major: the password file is root's alone" eval '[[ $OUT == "0:0 600" ]]'
    capture inside "$name" ps -o user,args
    expect "$major: the server runs as crushftp" eval 'grep -E "^crushftp +java" <<<"$OUT" >/dev/null'
    capture inside "$name" sh -c 'grep CapEff /proc/$(pgrep -f "java .*-d$")/status'
    expect "$major: the server has only CAP_NET_BIND_SERVICE" eval 'grep -q "0000000000000400" <<<"$OUT"'
    web_sign_in "$name"
    expect "$major: the administrator signs in with the password in the file" has "<response>success</response>"
    if [[ $major == 27 ]]; then
        expect "27: the server log is in the container's output" logged "$name" "Log target Console (container) started"
        capture inside "$name" sh -c 'tr "\0" " " </proc/$(pgrep -f "java .*-d$")/cmdline'
        expect "27: the server is told it runs in a container" has "-Dcrushmft.container=true"
        expect "27: CrushMFT leaves Java to the image" logged "$name" "a newer Java comes with a newer image"
    else
        sftp_upload "$name"
        expect "$major: an SFTP user signs in and uploads" has "uploaded.txt"
    fi
    capture logs "$name"
    if [[ $major == 11 ]]; then
        expect "11: a new 11 volume uses the vendor's own jars" lacks "plugins/lib now contains"
    fi

    before=$(inside "$name" cat /config/admin-password.txt)
    stop "$name"
    engine start "$RUN_ID-$name" >/dev/null
    started "$name" "$major: the volume starts again" || return
    capture logs "$name"
    expect "$major: a second start installs nothing" eval '[[ $(count "the volume is empty") -eq 1 ]]'
    expect "$major: a second start reads the build page and downloads nothing" eval 'has "is the newest build" && [[ $(count "downloading") -eq 1 ]]'
    capture inside "$name" cat /config/admin-password.txt
    expect "$major: a second start leaves the administrator alone" eval '[[ $OUT == "$before" ]]'

    capture engine stop -t 120 "$RUN_ID-$name"
    capture engine inspect -f '{{.State.ExitCode}}' "$RUN_ID-$name"
    expect "$major: a stop ends the server with its own shutdown" eval '[[ $OUT == 143 ]]'
}

scenario_fresh27() { fresh 27 fresh27; }
scenario_fresh11() { fresh 11 fresh11; }

# A new CrushFTP 10 volume, installed from the user's own zip.
scenario_own10() {
    local volume=$WORK/own10
    have_ten own10 || return
    mkdir -p "$volume"
    cp "$CRUSHFTP10_ZIP" "$volume/CrushFTP10.zip"
    start own10 -v "$volume:/config" -e CRUSHFTP_VERSION=10
    started own10 "own10: an empty volume with CrushFTP10.zip starts" || return
    capture logs own10
    expect "own10: CrushFTP 10 is installed from the zip, and nothing is downloaded" \
        eval 'has "from your own copy, /config/CrushFTP10.zip" && has "files installed" && lacks "downloading"'
    expect "own10: the first administrator is made" has "the first administrator of a new volume"
    web_sign_in own10
    expect "own10: the administrator signs in with the password in the file" has "<response>success</response>"
    stop own10
    engine start "$RUN_ID-own10" >/dev/null
    started own10 "own10: the volume starts again" || return
    capture logs own10
    expect "own10: a second start installs nothing" eval '[[ $(count "from your own copy") -eq 1 ]]'
    expect "own10: 10.8.5 starts without the warning about older versions" lacks "CVE-2025-54309"
    capture cmp "$CRUSHFTP10_ZIP" "$volume/CrushFTP10.zip"
    expect "own10: the zip is not changed or deleted" eval '((RC == 0))'
    stop own10

    engine run --rm --user 99:100 -v "$volume:/v" -v "$PWD/tests:/tests:ro" python:3-alpine \
        python3 /tests/age-build.py /v/CrushFTP.jar 10.8.4 >/dev/null || die "the installed version could not be aged"
    engine start "$RUN_ID-own10" >/dev/null
    expect "own10: a version before 10.8.5 is warned about CVE-2025-54309" logged own10 "a flaw in CrushFTP 10.8.4_"
}

# A volume as the old image and its Unraid template left it: CrushFTP 10
# unzipped by root, the admin_user_set marker, the administrator whose
# password that image set at every start to CRUSH_ADMIN_PASSWORD, which the
# template fills with crushadmin, and the statistics and sync databases its
# server made with the Derby 10.12 in the zip.
scenario_legacy() {
    local volume=$WORK/legacy before
    have_ten legacy || return
    mkdir -p "$volume"
    ten "$volume" crushadmin
    engine run --rm -v "$volume:/old" --entrypoint sh "$IMAGE" -c '
        cd /old && touch admin_user_set || exit 1
        java -Ddir=/old/ -jar plugins/lib/CrushFTPJarProxy.jar -d >/dev/null 2>&1 &
        server=$!
        for _ in $(seq 1 120); do
            [ -f statsDB/service.properties ] && [ -f syncsDB/service.properties ] && break
            sleep 1
        done
        sleep 5
        kill "$server"
        wait "$server"
        [ -f statsDB/service.properties ] && [ -f syncsDB/service.properties ]' ||
        die "the old image's databases could not be made"
    owned_by_nobody "$volume"

    start legacy -v "$volume:/var/opt/CrushFTP10" -e CRUSH_ADMIN_USER=crushadmin -e CRUSH_ADMIN_PASSWORD=crushadmin \
        -e CRUSH_ADMIN_PROTOCOL=http -e CRUSH_ADMIN_PORT=8080
    started legacy "legacy: a volume the old image made starts" || return
    capture logs legacy
    expect "legacy: the volume mapped at /var/opt/CrushFTP10 is used" has "/config contains CrushFTP 10"
    expect "legacy: it stays on CrushFTP 10, and nothing is downloaded" eval 'lacks "installing" && lacks "downloading"'
    expect "legacy: the start warns that CrushFTP 10 is at its end of life" has "CrushFTP 10 is at its end of life"
    expect "legacy: the owner of the volume's files is changed" has "files and folders in /config to 99:100"
    expect "legacy: the old administrator gets a new password once" has "the old image set this administrator's password at every start"
    expect "legacy: the template's crushadmin password is refused" has "CRUSH_ADMIN_PASSWORD contains a default password that is public"
    expect "legacy: the zip's BouncyCastle and Derby jars are replaced" has "plugins/lib now contains bcpkix-jdk18on"
    expect "legacy: the BouncyCastle resource 10.8.5 loads is added" has "now provides it from plugins/lib/bcprov-jdk18on.jar"
    expect "legacy: BouncyCastle loads" lacks "BCProxy:Failed to find"
    expect "legacy: nothing is refused for its owner" eval 'lacks "Permission denied" && lacks "permission denied" && lacks "AccessDenied"'
    capture inside legacy sh -c 'for jar in /usr/local/lib/crushftp-image/libraries/*.jar; do
            name=${jar##*/}; cmp "$jar" "/config/plugins/lib/${name%-[0-9]*}.jar" || exit 1; done'
    expect "legacy: plugins/lib contains every jar in the image" eval '((RC == 0))'
    expect "legacy: CrushFTP 10 opens the old statistics database on Derby 10.17" booted legacy statsDB
    web_sign_in legacy crushadmin
    expect "legacy: the old password no longer signs in" lacks "<response>success</response>"
    web_sign_in legacy
    expect "legacy: the new password signs in" has "<response>success</response>"
    sftp_upload legacy
    expect "legacy: an SFTP user signs in and uploads" has "uploaded.txt"
    capture inside legacy cat /config/CrushFTP.log
    expect "legacy: CrushFTP 10 finds every class it loads" eval 'lacks "ClassNotFoundException" && lacks "NoClassDefFoundError" && lacks "NoSuchMethodError"'

    before=$(inside legacy cat /config/admin-password.txt)
    stop legacy
    engine start "$RUN_ID-legacy" >/dev/null
    started legacy "legacy: the volume starts again" || return
    capture logs legacy
    expect "legacy: the reset happens once" eval '[[ $(count "the old image set this administrator") -eq 1 ]]'
    expect "legacy: a second start changes nothing in plugins/lib" eval '[[ $(count "plugins/lib now contains") -eq 1 ]]'
    expect "legacy: each start warns once that CrushFTP 10 is at its end of life" eval '[[ $(count "CrushFTP 10 is at its end of life") -eq 2 ]]'
    capture inside legacy cat /config/admin-password.txt
    expect "legacy: the password stays as it was" eval '[[ $OUT == "$before" ]]'
    stop legacy
    derby_version "$volume" statsDB
    expect "legacy: Derby 10.17 opens the 10.12 statistics database without changing its format" eval 'grep -Eq "^10\.12 *$" <<<"$OUT"'
}

# An installed 11 made to look older, so a start finds a newer build.
scenario_update() {
    local volume=$WORK/update aged
    mkdir -p "$volume"
    start update -v "$volume:/config" -e CRUSHFTP_VERSION=11
    started update "update: a new 11 volume starts" || return
    stop update
    aged=$(engine run --rm --user 99:100 -v "$volume:/v" -v "$PWD/tests:/tests:ro" python:3-alpine \
        python3 /tests/age-build.py /v/CrushFTP.jar) || die "the installed build could not be aged"
    engine run --rm --user 99:100 -v "$volume:/v" --entrypoint sh "$IMAGE" -c '
        mkdir -p /v/backup/image && for t in 20200101-000000 20200102-000000 20200103-000000; do
            : >"/v/backup/image/11.5.5_1-before-11.5.5_2-$t.zip"; done' || die "the old backups could not be made"

    start update-held -v "$volume:/config" -e CRUSHFTP_UPDATES=off
    started update-held "update: the aged volume starts with CRUSHFTP_UPDATES=off" || return
    capture logs update-held
    expect "update: CRUSHFTP_UPDATES=off looks for no newer build" eval 'has "CRUSHFTP_UPDATES=off" && lacks "downloading"'
    stop update-held
    engine rm -f "$RUN_ID-update-held" >/dev/null
    capture engine run --rm -v "$volume:/config" --entrypoint java "$IMAGE" "${HELPER[@]}" build /config
    expect "update: with CRUSHFTP_UPDATES=off the build stays the same" eval 'has "$aged"'

    engine start "$RUN_ID-update" >/dev/null
    started update "update: the aged volume starts" || return
    capture logs update
    expect "update: a newer build is found" has "is installed)"
    expect "update: it is installed over the program files" has "files installed"
    expect "update: the replaced files are backed up" has "replaced files are in backup/image/"
    expect "update: older backups are pruned" has "older backups deleted, the newest 3 kept"
    capture inside update ls /config/backup/image
    expect "update: three backups remain, the oldest gone" eval '[[ $(grep -c "\.zip$" <<<"$OUT") -eq 3 ]] && lacks "20200101-000000"'
    capture engine run --rm -v "$volume:/config" --entrypoint java "$IMAGE" "${HELPER[@]}" build /config
    expect "update: the aged build is replaced" eval 'lacks "$aged"'
    capture inside update ls /config/users/MainUsers
    expect "update: users stay" has "crushadmin"
    stop update

    # The same volume without its program files.
    engine run --rm --user 99:100 -v "$volume:/v" --entrypoint sh "$IMAGE" -c '
        cd /v && mkdir -p backup/gone && mv CrushFTP.jar plugins WebInterface backup/gone/' || die "the program files could not be moved away"
    capture engine run --rm --name "$RUN_ID-bare" -v "$volume:/config" "$IMAGE"
    expect "update: settings without a program stop the start" eval '((RC != 0)) && has "but no CrushFTP or CrushMFT program"'
    start bare -v "$volume:/config" -e CRUSHFTP_UPGRADE=27
    started bare "update: CRUSHFTP_UPGRADE=27 installs CrushMFT 27 on that volume" || return
    web_sign_in bare
    expect "update: its administrator signs in on 27" has "<response>success</response>"
    stop bare
}

# 10 to 11 and then 11 to 27, each with CRUSHFTP_UPGRADE.
scenario_upgrade() {
    local volume=$WORK/upgrade password=Upgrade-$RANDOM$RANDOM$RANDOM
    have_ten upgrade || return
    mkdir -p "$volume"
    ten "$volume" "$password"
    owned_by_nobody "$volume"
    start upgrade -v "$volume:/config" -e CRUSHFTP_VERSION=10
    started upgrade "upgrade: an installed 10 starts with CRUSHFTP_VERSION=10" || return
    expect "upgrade: CrushFTP 10 makes its statistics database" booted upgrade statsDB
    stop upgrade
    derby_version "$volume" statsDB
    expect "upgrade: Derby 10.17 made the statistics database" eval 'grep -Eq "^10\.17 *$" <<<"$OUT"'

    start upgrade -v "$volume:/config" -e CRUSHFTP_VERSION=27
    started upgrade "upgrade: the 10 volume starts with CRUSHFTP_VERSION=27" || return
    capture logs upgrade
    expect "upgrade: CRUSHFTP_VERSION does not upgrade an installed volume" has "this volume stays on CrushFTP 10"
    stop upgrade

    start upgrade -v "$volume:/config" -e CRUSHFTP_UPGRADE=11
    started upgrade "upgrade: 10 is upgraded to 11" || return
    capture logs upgrade
    expect "upgrade: the upgrade to 11 is logged" has "upgrading this volume from CrushFTP 10 to CrushFTP 11"
    expect "upgrade: 10's program files are moved into backup/image" has "program entries moved to backup/image/CrushFTP10-"
    expect "upgrade: 11 uses the image's Derby, which made 10's databases" has "plugins/lib now contains derby "
    capture engine run --rm -v "$volume:/config" --entrypoint java "$IMAGE" "${HELPER[@]}" build /config
    expect "upgrade: the volume runs 11" has "11 11."
    web_sign_in upgrade "$password"
    expect "upgrade: the administrator still signs in on 11" has "<response>success</response>"
    expect "upgrade: 11 opens the statistics database 10 made" booted upgrade statsDB
    stop upgrade

    start upgrade -v "$volume:/config"
    started upgrade "upgrade: the 11 volume starts without CRUSHFTP_UPGRADE" || return
    capture logs upgrade
    expect "upgrade: without CRUSHFTP_UPGRADE the volume stays on 11" eval 'has "contains CrushFTP 11" && lacks "upgrading this volume from CrushFTP 11"'
    stop upgrade

    start upgrade -v "$volume:/config" -e CRUSHFTP_UPGRADE=27
    started upgrade "upgrade: 11 is upgraded to 27" || return
    capture logs upgrade
    expect "upgrade: the upgrade to 27 is logged" has "upgrading this volume from CrushFTP 11 to CrushMFT 27"
    capture inside upgrade test -f /config/CrushMFT.jar
    expect "upgrade: CrushMFT 27 is at the top" eval '((RC == 0))'
    web_sign_in upgrade "$password"
    expect "upgrade: the administrator signs in on 27" has "<response>success</response>"
    stop upgrade
}

scenario_volumes() {
    mkdir -p "$WORK/one" "$WORK/two"
    capture engine run --rm --name "$RUN_ID-double" -v "$WORK/one:/config" -v "$WORK/two:/var/opt/CrushFTP10" "$IMAGE"
    expect "volumes: two volumes mapped to /config are refused" eval '((RC != 0)) && has "volumes are mapped to /config"'
    capture engine run --rm --name "$RUN_ID-version" -e CRUSHFTP_VERSION=12 "$IMAGE"
    expect "volumes: an unknown CRUSHFTP_VERSION is refused" eval '((RC != 0)) && has "CRUSHFTP_VERSION must be 27, 11 or 10"'
    capture engine run --rm --name "$RUN_ID-ten" -e CRUSHFTP_VERSION=10 "$IMAGE"
    expect "volumes: CrushFTP 10 on an empty volume is refused, and nothing is downloaded" \
        eval '((RC != 0)) && has "only from your own copy of CrushFTP10.zip" && lacks "downloading"'
    fetch_zip 11
    mkdir -p "$WORK/wrong10"
    cp "$WORK/zips/CrushFTP11.zip" "$WORK/wrong10/CrushFTP10.zip"
    capture engine run --rm --name "$RUN_ID-wrong10" -v "$WORK/wrong10:/config" -e CRUSHFTP_VERSION=10 "$IMAGE"
    expect "volumes: a CrushFTP10.zip that is not CrushFTP 10's is refused" \
        eval '((RC != 0)) && has "CrushFTP10.zip did not pass its checks" && lacks "files installed"'
    capture engine run --rm --name "$RUN_ID-memory" -e CRUSHFTP_MEMORY=lots "$IMAGE"
    expect "volumes: an unreadable CRUSHFTP_MEMORY is refused" eval '((RC != 0)) && has "CRUSHFTP_MEMORY must be a size"'
    capture engine run --rm --name "$RUN_ID-updates" -e CRUSHFTP_UPDATES=maybe "$IMAGE"
    expect "volumes: an unknown CRUSHFTP_UPDATES is refused" eval '((RC != 0)) && has "CRUSHFTP_UPDATES must be on or off"'
    local esc=$'\e'
    capture engine run --rm --name "$RUN_ID-banner" -e CRUSHFTP_VERSION=12 "$IMAGE"
    expect "volumes: the banner shows the image and its maintainer" eval 'has "CrushFTP dev" && has "by MarkusMcNugen, author and maintainer"'
    capture engine run --rm --name "$RUN_ID-plain" -e NO_COLOR=1 -e CRUSHFTP_VERSION=12 "$IMAGE"
    expect "volumes: NO_COLOR leaves every color out" eval 'has "by MarkusMcNugen" && lacks "$esc"'
    capture engine run --rm --name "$RUN_ID-nobanner" -e IMAGE_BANNER=off -e CRUSHFTP_VERSION=12 "$IMAGE"
    expect "volumes: IMAGE_BANNER=off leaves the banner out" eval 'lacks "MarkusMcNugen"'
    # A stand-in for curl prints a tag listing like Docker Hub's, so the
    # newer-image check runs without the network.
    local tags='{"count":5,"next":null,"previous":null,"results":[{"name":"latest"},{"name":"2"},{"name":"2.10.0"},{"name":"2.9.1"},{"name":"3"}]}'
    mkdir -p "$WORK/hub"
    printf '#!/bin/sh\necho %s\n' "'$tags'" >"$WORK/hub/curl"
    chmod 755 "$WORK/hub/curl"
    printf '2.9.1\n' >"$WORK/hub/older"
    printf '3.0.0\n' >"$WORK/hub/major"
    capture engine run --rm --name "$RUN_ID-newer" -e CRUSHFTP_VERSION=12 -v "$WORK/hub/curl:/usr/bin/curl:ro" \
        -v "$WORK/hub/older:/usr/local/lib/crushftp-image/version:ro" "$IMAGE"
    expect "volumes: the banner shows a newer image of the same major" \
        eval 'has "a newer image, 2.10.0, is available: run docker pull markusmcnugen/crushftp:latest,"'
    capture engine run --rm --name "$RUN_ID-major" -e CRUSHFTP_VERSION=12 -v "$WORK/hub/curl:/usr/bin/curl:ro" \
        -v "$WORK/hub/major:/usr/local/lib/crushftp-image/version:ro" "$IMAGE"
    expect "volumes: a major with no tag on Docker Hub yet starts as usual" \
        eval 'has "CrushFTP 3.0.0" && has "CRUSHFTP_VERSION must be 27, 11 or 10" && lacks "a newer image"'
    start anonymous
    local i
    for ((i = 0; i < 30; i++)); do
        capture logs anonymous
        has "unnamed volume" && break
        sleep 1
    done
    expect "volumes: a container with no volume mapped is warned" has "lost when this container is removed"
    engine rm -f "$RUN_ID-anonymous" >/dev/null
}

# compose.yaml's hardening: only the capabilities it grants, and no new
# privileges.
scenario_hardened() {
    local volume=$WORK/hardened
    mkdir -p "$volume"
    start hardened -v "$volume:/config" --security-opt no-new-privileges:true --cap-drop ALL \
        --cap-add CHOWN --cap-add DAC_OVERRIDE --cap-add KILL --cap-add SETGID --cap-add SETPCAP \
        --cap-add SETUID --cap-add NET_BIND_SERVICE
    started hardened "hardened: the capabilities compose.yaml grants are enough to start" || return
    web_sign_in hardened
    expect "hardened: the administrator signs in" has "<response>success</response>"
    expect "hardened: ports below 1024 open" logged hardened "PORT=21"
    capture engine stop -t 120 "$RUN_ID-hardened"
    capture engine inspect -f '{{.State.ExitCode}}' "$RUN_ID-hardened"
    expect "hardened: a stop still ends the server with its own shutdown" eval '[[ $OUT == 143 ]]'
}

main() {
    [[ -n $ENGINE ]] || die "neither docker nor podman was found"
    if [[ -z $IMAGE ]]; then
        IMAGE=crushftp:test
        engine build -q -t "$IMAGE" . >/dev/null || die "the image could not be built"
    fi
    build_client
    local scenarios
    read -r -a scenarios <<<"${SCENARIOS:-${ALL_SCENARIOS[*]}}"
    for scenario in "${scenarios[@]}"; do
        printf '# %s\n' "$scenario"
        "scenario_$scenario"
    done
    printf '\n%d passed, %d failed, %d skipped\n' "$PASSED" "$FAILED" "$SKIPPED"
    if ((SKIPPED)); then
        printf 'skipped: %s\n' "${SKIPS[@]}"
    fi
    if ((FAILED)); then
        printf 'failed: %s\n' "${FAILURES[@]}"
        exit 1
    fi
}

main
