#!/bin/sh
# usage: build.sh <base.jar from jxe2jar> <dir with ecj.jar + asm jars> <work dir>
set -e
HERE=$(cd "$(dirname "$0")/.." && pwd); BASE=$1; T=$2; W=$3
CP=$T/asm-9.7.jar:$T/asm-tree-9.7.jar
mkdir -p "$W/in" "$W/tool" "$W/map" "$W/drive" "$W/standby"
unzip -qo "$BASE" 'de/vw/mib/asl/internal/navigation/map/mainmap/touchgestures/*' 'de/vw/mib/asl/internal/car/fpa/*' \
  'de/vw/mib/asl/internal/system/AslTargetSystemPowerManagementHandling.class' -d "$W/in"
javac -cp "$CP" -d "$W/tool" "$HERE/build/Patch.java"
java -cp "$CP:$W/tool" Patch notifier "$W/in" "$W/map"
java -cp "$CP:$W/tool" Patch map "$W/in" "$W/map"
java -cp "$CP:$W/tool" Patch drive "$W/in" "$W/drive"
java -cp "$CP:$W/tool" Patch standby "$W/in" "$W/standby"
# Compile helpers for the unit's Java level against the firmware's own class library
for p in map drive standby; do
  java -jar "$T/ecj.jar" -source 1.3 -target 1.2 -nowarn -g:none -bootclasspath "$W/$p:$BASE" -d "$W/$p" "$HERE/$p"/*.java
done
(cd "$W/map" && jar cf "$HERE/../PinchFollow.jar" de)
(cd "$W/drive" && jar cf "$HERE/../ReselectDriveMode.jar" de)
(cd "$W/standby" && jar cf "$HERE/../LongStandby.jar" de)
