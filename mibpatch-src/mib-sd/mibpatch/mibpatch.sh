#!/bin/sh
# Installs, removes or shows the Superb HMI patches (PinchFollow, ReselectDriveMode, LongStandby),
# and shows how full the DAB storage is. Started by the GEM screen "MIB_patches" (on MMX), or from a shell:
#   sh /net/mmx/fs/sda0/mibpatch/mibpatch.sh install|remove|status|dab

HERE=$(dirname "$0")
CARD=$(dirname "$HERE")
NAMES="PinchFollow ReselectDriveMode LongStandby"
# Replaced by ReselectDriveMode. It patches the same class, so install and remove delete it from the unit.
OBSOLETE="ReselectIndividual"
LSD_JXE_SIZE=55840933   # /ifs/lsd.jxe of MU 1440 (variants 50 and 70), the classes the patches were built for

# On MMX the app partition is local; from the RCC shell it is reached over /net/mmx.
if [ -d /mnt/app/eso/hmi/lsd ]; then
    ROOT=""
else
    ROOT=/net/mmx
fi
APP=$ROOT/mnt/app
LSD_DIR=$APP/eso/hmi/lsd
LSD=$LSD_DIR/lsd.sh
JARS=$LSD_DIR/jars
JXE=$ROOT/ifs/lsd.jxe
BLOCK=$HERE/lsd-mibpatch.sh
LOG=$HERE/log.txt

export PATH=/proc/boot:/bin:/usr/bin:/sbin:/usr/sbin:$ROOT/bin:$ROOT/usr/bin:$APP/armle/bin:$APP/armle/usr/bin
unset LD_PRELOAD

# The card is mounted read-only; make it writable for the log and the lsd.sh copy.
mount -uw "$CARD" 2>/dev/null || mount -uw "${CARD#/net/mmx}" 2>/dev/null
if ! (: >> "$LOG") 2>/dev/null; then
    LOG=/dev/null
fi

finish() {
    sync
    mount -ur "$CARD" 2>/dev/null || mount -ur "${CARD#/net/mmx}" 2>/dev/null
    exit "$1"
}

say() {
    echo "$*"
    echo "$*" >> "$LOG"
}

fail() {
    say "ERROR: $*"
    say "Stopped."
    finish 1
}

file_size() {
    set -- $(ls -l "$1" 2>/dev/null)
    echo "$5"
}

# QNX grep rejects an empty pattern; sed prints the number of the last line (nothing for an empty file).
line_count() {
    sed -n '$=' "$1"
}

is_number() {
    case "$1" in
        ''|*[!0-9]*) return 1 ;;
        *) return 0 ;;
    esac
}

check_unit() {
    [ -f "$LSD" ] || fail "$LSD not found."
    size=$(file_size "$JXE")
    [ "$size" = "$LSD_JXE_SIZE" ] || fail "$JXE has ${size:-no} bytes, the patches need MU 1440 ($LSD_JXE_SIZE bytes). Nothing changed."
    [ "$(grep -c '^BOOTCLASSPATH=-Xbootclasspath/a:' "$LSD")" = 1 ] || fail "lsd.sh: BOOTCLASSPATH=-Xbootclasspath/a: line not found exactly once. Nothing changed."
    [ "$(grep -c '^\$J9 ' "$LSD")" = 1 ] || fail "lsd.sh: \$J9 start line not found exactly once. Nothing changed."
}

mount_rw() {
    mount -uw "$APP" || fail "Cannot mount $APP writable. Nothing changed."
}

mount_ro() {
    sync
    mount -ur "$APP" 2>/dev/null
}

# Writes lsd.sh without our block (and with the current block if $1 is "add") to lsd.sh.mibpatch-new.
build_lsd() {
    if [ "$1" = add ]; then
        sed -e '/^## MIB patch begin/,/^## MIB patch end/d' \
            -e "/^BOOTCLASSPATH=-Xbootclasspath\/a:/r $BLOCK" "$LSD" > "$LSD.mibpatch-new"
    else
        sed -e '/^## MIB patch begin/,/^## MIB patch end/d' "$LSD" > "$LSD.mibpatch-new"
    fi || fail "sed failed. lsd.sh unchanged."
}

# Checks lsd.sh.mibpatch-new: expected line count, one start line, block present ($1=1) or absent ($1=0).
check_new() {
    new="$LSD.mibpatch-new"
    old_block=$(sed -n '/^## MIB patch begin/,/^## MIB patch end/p' "$LSD" | sed -n '$=')
    old_lines=$(line_count "$LSD")
    block_lines=$(line_count "$BLOCK")
    new_lines=$(line_count "$new")
    ok=1
    for n in "${old_block:-0}" "$old_lines" "$block_lines" "$new_lines"; do
        is_number "$n" || ok=0
    done
    if [ $ok = 1 ]; then
        expect=$((old_lines - ${old_block:-0}))
        [ "$1" = 1 ] && expect=$((expect + block_lines))
        [ "$new_lines" = "$expect" ] || ok=0
    fi
    [ "$(grep -c '^## MIB patch begin' "$new")" = "$1" ] || ok=0
    [ "$(grep -c '^## MIB patch end' "$new")" = "$1" ] || ok=0
    [ "$(grep -c '^\$J9 ' "$new")" = 1 ] || ok=0
    if [ $ok = 0 ]; then
        rm -f "$new"
        fail "The edited lsd.sh did not check out. lsd.sh unchanged."
    fi
}

replace_lsd() {
    cp "$LSD.mibpatch-new" "$LSD" || fail "Copying the edited lsd.sh failed. Restore it from $LSD.mibpatch-orig."
    rm -f "$LSD.mibpatch-new"
}

show_markers() {
    for name in $NAMES; do
        if [ -e "$HERE/$name.on" ]; then
            say "  $name: marker on this card, active after a restart"
        else
            say "  $name: no marker on this card, not used"
        fi
    done
}

remove_obsolete() {
    for name in $OBSOLETE; do
        if [ -e "$JARS/$name.jar" ]; then
            rm -f "$JARS/$name.jar"
            say "Old $name.jar removed"
        fi
    done
}

install() {
    say "== install"
    check_unit
    for name in $NAMES; do
        [ -f "$HERE/$name.jar" ] || fail "$HERE/$name.jar missing. Nothing changed."
    done
    [ -f "$BLOCK" ] || fail "$BLOCK missing. Nothing changed."
    mount_rw
    if [ ! -f "$LSD.mibpatch-orig" ]; then
        cp "$LSD" "$LSD.mibpatch-orig" || fail "Backup of lsd.sh failed. Nothing changed."
        say "lsd.sh saved as lsd.sh.mibpatch-orig"
    fi
    cp "$LSD" "$HERE/lsd.sh.before-install"
    mkdir -p "$JARS"
    for name in $NAMES; do
        cp "$HERE/$name.jar" "$JARS/$name.jar" || fail "Copying $name.jar failed."
        [ "$(file_size "$JARS/$name.jar")" = "$(file_size "$HERE/$name.jar")" ] || fail "$name.jar on the unit has the wrong size."
        say "$name.jar copied"
    done
    build_lsd add
    check_new 1
    replace_lsd
    remove_obsolete
    mount_ro
    say "lsd.sh updated. Installed."
    show_markers
    say "Restart the unit to use the patches."
}

remove() {
    say "== remove"
    [ -f "$LSD" ] || fail "$LSD not found."
    mount_rw
    if grep -q '^## MIB patch begin' "$LSD"; then
        build_lsd remove
        check_new 0
        replace_lsd
        say "Block removed from lsd.sh"
    else
        say "lsd.sh has no patch block"
    fi
    for name in $NAMES; do
        if [ -e "$JARS/$name.jar" ]; then
            rm -f "$JARS/$name.jar"
            say "$name.jar removed"
        fi
    done
    remove_obsolete
    mount_ro
    say "Removed. Restart the unit. The original lsd.sh stays saved as lsd.sh.mibpatch-orig."
}

status() {
    say "== status"
    size=$(file_size "$JXE")
    if [ "$size" = "$LSD_JXE_SIZE" ]; then
        say "Firmware: lsd.jxe matches MU 1440"
    else
        say "Firmware: lsd.jxe has ${size:-no} bytes, NOT the MU 1440 the patches need"
    fi
    if grep -q '^## MIB patch begin' "$LSD"; then
        say "lsd.sh: patch block installed"
    else
        say "lsd.sh: no patch block"
    fi
    for name in $NAMES; do
        if [ -e "$JARS/$name.jar" ]; then
            say "Unit: $name.jar installed ($(file_size "$JARS/$name.jar") bytes)"
        else
            say "Unit: $name.jar not installed"
        fi
    done
    for name in $OBSOLETE; do
        if [ -e "$JARS/$name.jar" ]; then
            say "Unit: old $name.jar still installed, Install removes it"
        fi
    done
    show_markers
    if grep -q 'NavActiveIgnore.jar' "$LSD"; then
        mib_line="line in lsd.sh"
    else
        mib_line="no line in lsd.sh"
    fi
    if [ -e "$JARS/NavActiveIgnore.jar" ]; then
        say "M.I.B. NavActiveIgnore: JAR installed, $mib_line"
    else
        say "M.I.B. NavActiveIgnore: JAR not installed, $mib_line"
    fi
    if [ -f "$ROOT/tmp/mibpatch-boot.txt" ]; then
        say "Last start: $(cat "$ROOT/tmp/mibpatch-boot.txt")"
    else
        say "Last start: no record (block not active at the last start)"
    fi
}

# DAB storage (read-only). FreeDABfix empties these folders; full storage there is said to cause reboot loops.
RCC_PERSIST=/net/rcc/mnt/efs-persist
OLS=$ROOT/mnt/ols
DAB_HISTORY=$HERE/dab-storage.log

# Prints "used total use%" (KB) from the last line of df -k output on stdin, or nothing.
df_usage() {
    line=$(tail -1)
    set -- $line
    is_number "$2" && is_number "$3" && echo "$3 $2 $5"
}

# Usage of the file system holding $1; $2 (optional) is the same place as seen on RCC, asked there directly.
fs_usage() {
    usage=$(df -k "$1" 2>/dev/null | df_usage)
    if [ -z "$usage" ] && [ -n "$2" ]; then
        usage=$(on -f rcc df -k "$2" 2>/dev/null | df_usage)
    fi
    echo "$usage"
}

# Prints "<KB> KB, <n> files" for everything below directory $1 (there is no du on the unit).
dir_usage() {
    if [ ! -d "$1" ]; then
        echo "not found"
        return
    fi
    ls -lR "$1" > /tmp/mibpatch-ls.txt 2>/dev/null
    bytes=0
    files=0
    while read -r perm links owner group size rest; do
        case "$perm" in
            -*)
                is_number "$size" && bytes=$((bytes + size))
                files=$((files + 1))
                ;;
        esac
    done < /tmp/mibpatch-ls.txt
    rm -f /tmp/mibpatch-ls.txt
    echo "$((bytes / 1024)) KB, $files files"
}

show_fs() {
    usage=$(fs_usage "$2" "$3")
    if [ -n "$usage" ]; then
        set -- "$1" $usage
        say "$1: $2 of $3 KB used ($4)"
        history="$history $1=$2/$3"
    else
        say "$1: not reachable"
        history="$history $1=?"
    fi
}

show_dir() {
    usage=$(dir_usage "$2")
    say "  $1: $usage"
    if [ "$usage" = "not found" ]; then
        history="$history $1=-"
    else
        history="$history $1=$(echo "$usage" | sed 's/ KB.*//')KB"
    fi
}

dab() {
    # The unit's clock often still reads 1970 shortly after start, so number the runs as well.
    runs=$(sed -n '$=' "$DAB_HISTORY" 2>/dev/null)
    run=$((${runs:-0} + 1))
    now=$(/net/rcc/usr/bin/date '+%Y-%m-%d_%H:%M' 2>/dev/null)
    case "$now" in
        1970*) now="" ;;
    esac
    say "== DAB storage, run $run${now:+, $now}"
    history="run=$run${now:+ date=$now}"
    show_fs "MMX-ols" "$OLS"
    show_dir "ols/rcc/epg" "$OLS/rcc/epg"
    show_fs "RCC-efs-persist" "$RCC_PERSIST" /mnt/efs-persist
    for dir in persistence irc core; do
        show_dir "$dir" "$RCC_PERSIST/$dir"
    done
    # Crash dumps: the file names tell which RCC process crashed.
    ls -l "$RCC_PERSIST/core" 2>/dev/null | while read -r perm links owner group size month day time name; do
        case "$perm" in
            -*) say "    $name ($size bytes, $month $day $time)" ;;
        esac
    done
    if [ -e "$RCC_PERSIST/SWDL/FileCopyInfo/ExceptionList.info" ]; then
        say "ExceptionList.info: present (FreeDABfix would delete it)"
    else
        say "ExceptionList.info: absent"
    fi
    echo "$history" >> "$DAB_HISTORY" 2>/dev/null
    echo "df -k:" >> "$LOG"
    df -k 2>/dev/null >> "$LOG"
    # Only the writable flash partitions; RAM disks and image mounts always show 100%.
    df -k 2>/dev/null | grep -e '^/dev/mnand0t' -e '^/dev/fs0p' \
        | grep -e ' 8[0-9]% ' -e ' 9[0-9]% ' -e ' 100% ' > /tmp/mibpatch-full.txt
    if [ -s /tmp/mibpatch-full.txt ]; then
        say "  MMX flash partitions 80% full or more (full list in mibpatch/log.txt):"
        while read -r line; do
            say "  $line"
        done < /tmp/mibpatch-full.txt
    else
        say "  No MMX flash partition is 80% full or more (full list in mibpatch/log.txt)"
    fi
    rm -f /tmp/mibpatch-full.txt
    say "One line per run is kept in mibpatch/dab-storage.log"
}

echo "" >> "$LOG"
case "$1" in
    install) install ;;
    remove) remove ;;
    status) status ;;
    dab) dab ;;
    *) echo "Usage: sh $0 install|remove|status|dab"; finish 1 ;;
esac
finish 0
