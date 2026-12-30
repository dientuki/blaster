set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

export BLASTER_DATA="${BLASTER_DATA:-$HOME/.local/share/blaster}"
export BLASTER_UID="$(id -u)"
export BLASTER_GID="$(id -g)"
BLASTER_IMAGE_TAG="$(sha256sum Dockerfile | cut -c1-12)"
export BLASTER_IMAGE_TAG
PACKAGE=com.dientuki.blaster.dev

die() {
    echo "$*" >&2
    exit 1
}

version_code() {
    local number='(0|[1-9][0-9]?)'
    [[ "$1" =~ ^$number\.$number\.$number(-beta\.([1-9][0-9]?))?$ ]] && [ "${BASH_REMATCH[5]:-1}" -le 98 ] || return 1
    echo $((BASH_REMATCH[1] * 1000000 + BASH_REMATCH[2] * 10000 + BASH_REMATCH[3] * 100 + ${BASH_REMATCH[5]:-99}))
}

ensure_image() {
    mkdir -p "$BLASTER_DATA"
    docker image inspect "blaster-build:$BLASTER_IMAGE_TAG" > /dev/null 2>&1 || docker compose build build
}

run_gradle() {
    ensure_image
    docker compose run --rm -T build gradle --no-daemon --console=plain "$@"
}

check_release_manifest() {
    local manifest=app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml
    local forbidden='android\.permission\.(INTERNET|ACCESS_NETWORK_STATE|READ_EXTERNAL_STORAGE|WRITE_EXTERNAL_STORAGE|MANAGE_EXTERNAL_STORAGE|READ_MEDIA_AUDIO)'
    local found
    [ -f "$manifest" ] || die "The merged release manifest is missing: $manifest"
    found="$(grep -oE "android:name=\"$forbidden\"" "$manifest" || true)"
    [ -z "$found" ] || die "Forbidden permission in the merged release manifest:"$'\n'"$found"
}

check_release_code() {
    local usage=app/build/outputs/mapping/release/usage.txt
    local class removed found="" worker="com.dientuki.blaster.LoudnessWorker"
    [ -f "$usage" ] || die "The report of R8 is missing: $usage"
    for class in androidx.work.OverwritingInputMerger com.dientuki.blaster.PlayerAction "$worker"; do
        local parameters=""
        [ "$class" != "$worker" ] || parameters="android.content.Context,androidx.work.WorkerParameters"
        removed="$(awk -v class="$class" -v constructor="void <init>($parameters)" '
            $0 == class { print "whole"; exit }
            /^[^ ]/ { inside = ($0 == class ":") }
            inside && /^ / && substr($0, length($0) - length(constructor) + 1) == constructor { print "constructor"; exit }
        ' "$usage")"
        [ -z "$removed" ] || found+=$'\n'"$class ($removed)"
    done
    [ -z "$found" ] || die "R8 removes what is created by name:$found"
}

start_adb() {
    ensure_image
    docker compose up -d --wait adb > /dev/null 2>&1 \
        || die "The adb server did not start. Is another adb server using port 5037 on this computer?"
}

run_adb() {
    docker compose exec -T adb adb "$@"
}

require_phone() {
    start_adb
    local devices
    devices="$(run_adb devices | tail -n +2 | grep -v '^[[:space:]]*$' || true)"
    [ -n "$devices" ] || die "No phone found. Connect it by USB with USB debugging on, or pair it with bin/adb."
    [ "$(wc -l <<< "$devices")" -eq 1 ] || die "Several phones are connected. Leave only one:"$'\n'"$devices"
    case "$devices" in
        *unauthorized*) die "The phone is not authorized. Accept the debugging prompt on its screen." ;;
        *$'\t'device) ;;
        *) die "The phone is not ready: $devices" ;;
    esac
}
