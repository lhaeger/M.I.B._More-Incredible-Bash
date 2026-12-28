## MIB patch begin
## Patch JARs go first on the boot classpath, each only while an SD card holds its marker
## mibpatch/<name>.on. Without the card the interface starts unpatched.
## The card is not mounted yet when lsd.sh runs, so wait for it (only if a card is present, at most 30 s).
MIBPATCH_JARS=""
MIBPATCH_WAIT=0
for MIBPATCH_SD in sda0 sdb0; do
    if [ -e /dev/$MIBPATCH_SD ]; then
        while [ ! -d /fs/$MIBPATCH_SD ] && [ $MIBPATCH_WAIT -lt 30 ]; do
            sleep 1
            MIBPATCH_WAIT=$((MIBPATCH_WAIT + 1))
        done
    fi
done
for MIBPATCH_NAME in PinchFollow ReselectDriveMode LongStandby; do
    MIBPATCH_JAR=$BASE_DIR/lsd/jars/$MIBPATCH_NAME.jar
    if [ -e /fs/sda0/mibpatch/$MIBPATCH_NAME.on ] || [ -e /fs/sdb0/mibpatch/$MIBPATCH_NAME.on ]; then
        if [ -e $MIBPATCH_JAR ]; then
            MIBPATCH_JARS="$MIBPATCH_JARS${MIBPATCH_JARS:+:}$MIBPATCH_JAR"
        fi
    fi
done
## In front of the other options, so lines below that append ":<jar>" still extend the /a: list.
if [ -n "$MIBPATCH_JARS" ]; then
    BOOTCLASSPATH="-Xbootclasspath/p:$MIBPATCH_JARS $BOOTCLASSPATH"
fi
MIBPATCH_MSG="MIBPATCH: waited ${MIBPATCH_WAIT}s, patch JARs: ${MIBPATCH_JARS:-none}"
echo "$MIBPATCH_MSG"
echo "$MIBPATCH_MSG" > /tmp/mibpatch-boot.txt 2>/dev/null
## MIB patch end
