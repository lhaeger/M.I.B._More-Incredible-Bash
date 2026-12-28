#!/bin/sh
# Adds the Superb HMI patches to an M.I.B. SD card (run on the Mac, card mounted).
# Usage: sh prepare_sd.sh <card root> [patch names to enable]
#   Names set the markers (only those patches are used). Without names, existing markers stay as they are;
#   a card without any marker gets PinchFollow only. Example: sh prepare_sd.sh /Volumes/MIB PinchFollow
# Repeat it to update the files.
set -eu

here=$(cd "$(dirname "$0")" && pwd)
patches=$(dirname "$here")
card=${1:?usage: prepare_sd.sh <card root> [patch names]}
shift
names=${*:-}
esd="$card/esd/Launcher-sda0.esd"

[ -f "$esd" ] && [ -f "$card/VERSION" ] || { echo "$card does not look like an M.I.B. card (esd/Launcher-sda0.esd, VERSION)."; exit 1; }
for name in $names; do
    case $name in
        PinchFollow|ReselectDriveMode|LongStandby) ;;
        *) echo "Unknown patch: $name"; exit 1 ;;
    esac
done
(cd "$patches" && shasum -a 256 -c SHA256SUMS)

mkdir -p "$card/mibpatch"
for f in "$here"/mibpatch/*.sh "$patches/lsd-mibpatch.sh" "$patches/PinchFollow.jar" "$patches/ReselectDriveMode.jar" "$patches/LongStandby.jar"; do
    COPYFILE_DISABLE=1 command cp -f -X "$f" "$card/mibpatch/"
done

# The screen is appended to M.I.B.'s original menu file; a later run starts again from that original.
if grep -q '^screen MIB_patches ' "$esd"; then
    [ -f "$esd.mibpatch-orig" ] || { echo "Launcher-sda0.esd has the screen but no .mibpatch-orig to start from."; exit 1; }
    command cp -f -X "$esd.mibpatch-orig" "$esd"
else
    command cp -f -X "$esd" "$esd.mibpatch-orig"
fi
{ printf '\r\n'; sed 's/$/\r/' "$here/mibpatch-screen.esd"; } >> "$esd"
echo "GEM screen MIB_patches written to Launcher-sda0.esd (original kept as Launcher-sda0.esd.mibpatch-orig)"

# ReselectIndividual became ReselectDriveMode: drop the old JAR from the card and carry its marker over.
rm -f "$card/mibpatch/ReselectIndividual.jar"
if [ -e "$card/mibpatch/ReselectIndividual.on" ]; then
    mv -f "$card/mibpatch/ReselectIndividual.on" "$card/mibpatch/ReselectDriveMode.on"
    echo "Marker ReselectIndividual.on renamed to ReselectDriveMode.on"
fi

if [ -n "$names" ]; then
    rm -f "$card"/mibpatch/*.on
    for name in $names; do
        : > "$card/mibpatch/$name.on"
    done
elif ! ls "$card"/mibpatch/*.on >/dev/null 2>&1; then
    : > "$card/mibpatch/PinchFollow.on"
fi
dot_clean -m "$card/mibpatch" 2>/dev/null || true
rm -f "$card/esd/._Launcher-sda0.esd" "$card/esd/._Launcher-sda0.esd.mibpatch-orig"
echo "Markers: $(cd "$card/mibpatch" && ls *.on | tr '\n' ' ')"
