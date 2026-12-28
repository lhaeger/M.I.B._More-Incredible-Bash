# Branch `mibpatch`: Superb HMI patches for MU 1440 on M.I.B. 3.6.0

This branch is M.I.B. 3.6.0 (tag `V3.6.0`) with the HMI patches for the Skoda Superb Columbus
(MHI2_ER_SKG13_P4526, software 1440) already added, the way `mibpatch-src/mib-sd/prepare_sd.sh` puts them on a card:

- `mibpatch/`: GEM scripts (`install.sh`, `status.sh`, `dab.sh`, `remove.sh`), `mibpatch.sh` and `lsd-mibpatch.sh`.
- `esd/Launcher-sda0.esd`: the GEM screen `MIB_patches` appended under `=>M.I.B.<=`.
- `mibpatch-src/`: sources, build script, tests, card installer and the full README (`mibpatch-src/README.md`).

The patch JARs (`PinchFollow.jar`, `ReselectDriveMode.jar`, `LongStandby.jar`) are not in the repo: they contain modified classes from the
unit's own firmware. Build them from your own `lsd.jxe`:

1. Convert `lsd.jxe` to `base.jar` with github.com/luka-dev/jxe2jar.
2. `sh mibpatch-src/src/build/build.sh <base.jar> <dir with ecj.jar, asm-9.7.jar, asm-tree-9.7.jar> <work dir>`
   writes the JARs to `mibpatch-src/`. `mibpatch-src/SHA256SUMS` holds the checksums of the JARs built from
   the 1440 variant-70 `lsd.jxe` (SHA-1 9cca8cc724489f6c85cac1a52e8a725369be9bdd).
3. `sh mibpatch-src/mib-sd/prepare_sd.sh <card root> [PinchFollow] [ReselectDriveMode] [LongStandby]` copies them with the scripts
   to an M.I.B. card and sets the markers.

Then continue with "Install with M.I.B." in `mibpatch-src/README.md`.
