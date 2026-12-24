# Columbus patches for MHI2_ER_SKG13_P4526, MU1440 only

| File | Effect |
|---|---|
| `PinchFollow.jar` | Pinch zoom keeps following the car. A dragged map stays put until the follow button is pressed. |
| `ReselectDriveMode.jar` | Once per ignition cycle, selects the active drive mode (Eco, Comfort, Normal, Sport, Individual, ...) once more, so the car applies all its settings again (e.g. E in the gearbox). Replaces `ReselectIndividual.jar` (kept in `archive/`), which did this for Individual only. |

Tested on a computer, in the qemu-mhi2 emulator and in the car (2026-12-24, both work as expected). Built from the variant-70 image; do not use with any other firmware version.

## Before installing
1. Make a full M.I.B. backup and copy it off the SD card.
2. Make sure you can reach a shell (M.I.B. / RCC) without the touchscreen interface. Pulling the card
   (below) is the first fallback, the shell the last.
3. Connect external power. Work only while parked.

## Install with M.I.B. (3.6.0)
1. On the Mac, with the M.I.B. card mounted: `sh mib-sd/prepare_sd.sh /Volumes/<card>`.
   It copies the JARs and scripts to `mibpatch/` on the card, adds the GEM screen `MIB_patches` to
   `esd/Launcher-sda0.esd` (original kept as `.mibpatch-orig`) and creates the marker `mibpatch/PinchFollow.on`.
   Names as arguments set the markers (e.g. `PinchFollow ReselectDriveMode`); without names, existing markers stay.
2. Card in slot SD1, GEM -> `=>M.I.B.<=` -> `MIB_patches` -> "Install or update patches".
   The script refuses anything but MU 1440 (`/ifs/lsd.jxe` size) or an `lsd.sh` it does not recognise, and then
   changes nothing. It saves the unit's `lsd.sh` as `lsd.sh.mibpatch-orig` (first install only) and on the card as
   `mibpatch/lsd.sh.before-install`, copies both JARs to `/eso/hmi/lsd/jars/` and inserts the block from
   `lsd-mibpatch.sh` below the `BOOTCLASSPATH=-Xbootclasspath/a:` line. Output also goes to `mibpatch/log.txt`.
3. Restart the unit (`lsd.sh` runs only at a cold start).

If the GEM screen does not show up: put `sh /net/mmx/fs/sda0/mibpatch/mibpatch.sh install` into `mod/command.sh`
and use M.I.B. -> Advanced settings -> "Run individual script".

NavActiveIgnore is optional in M.I.B. (GEM -> Navigation -> NavActiveIgnore) and not installed by default.
If you enable it before or after this patch, both work together: J9 uses both `-Xbootclasspath/p:` options (checked in the emulator:
J9 opened both JARs), and the classes do not overlap.

## Switching patches on and off
A patch JAR is used only while a card in SD1 or SD2 holds its marker `mibpatch/PinchFollow.on` or
`mibpatch/ReselectDriveMode.on`. Pull the card (or delete a marker) and restart: the interface starts unpatched.
- Without a card there is no delay. With a card, `lsd.sh` waits until it is mounted (2 to 3 s in the emulator, at most 30 s).
  If the card is not mounted within 30 s, the patches stay off.
- GEM `MIB_patches` -> "Show status" lists firmware check, installed files, markers and what the last start used.
- Checked in the emulator (card with marker, card without markers, no card). Only SD1 was tested there.

## DAB storage
GEM `MIB_patches` -> "Show DAB storage" only reads: usage of `/mnt/ols` and the RCC `efs-persist` partition, the size of
the folders FreeDABfix would empty, and any MMX flash partition at 80 % or more. Each run adds one line to
`mibpatch/dab-storage.log`, so growth after trips abroad becomes visible.

## Updating from ReselectIndividual
Run `prepare_sd.sh` on the card (it renames `ReselectIndividual.on` to `ReselectDriveMode.on` and drops the old JAR from the
card), then GEM -> "Install or update patches" and restart. Install deletes `ReselectIndividual.jar` from the unit; both patch
the same class and must never be loaded together. Until you run Install, the unit simply starts without the gearbox patch.

## Remove
GEM `MIB_patches` -> "Remove patches", then restart. It deletes the block and both JARs and leaves the rest of
`lsd.sh` (including M.I.B.'s lines) as it is. `lsd.sh.mibpatch-orig` stays on the unit.
Without GEM: restore `lsd.sh.mibpatch-orig` from a shell (it does not contain later M.I.B. changes).

## Gearbox delay
Default 5 s after ignition on, counted again from the first engine start. To change it, add above the `$J9` start line in `lsd.sh`:
`VMOPTIONS="$VMOPTIONS -Dmibpatch.drive.delayMs=8000"` (500 to 60000)

The factory reset to D may be required by the car's type approval. Check before using this on public roads.

## Rebuild
`src/build/build.sh <base.jar> <tools dir> <work dir>`; base.jar is `lsd.jxe` converted with luka-dev/jxe2jar,
the tools dir holds `ecj.jar`, `asm-9.7.jar` and `asm-tree-9.7.jar`. Tests are in `src/test`.
