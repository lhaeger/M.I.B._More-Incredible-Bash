package de.vw.mib.asl.internal.car.fpa;

import de.vw.mib.genericevents.EventGeneric;
import org.dsi.ifc.powermanagement.ClampSignal;

/**
 * Once per ignition cycle, selects the drive mode the car reports as active once more,
 * exactly like tapping its already selected icon, so the car applies all its settings again
 * (for example E in the gearbox for Eco or Individual). Called from the patched StateWork.
 */
final class ReselectDriveMode {
    // Known profiles: CHARISMAPROFILES_COMFORT (1) to CHARISMAPROFILES_OFFROADLEVEL4 (12).
    // 255 (CHARISMAPROFILES_NOPROFILE_INIT) and anything unknown are left alone.
    static final int FIRST_PROFILE = 1;
    static final int LAST_PROFILE = 12;
    static final int EV_TIMER = 1970007;           // private timer event of this target
    static final int EV_USER_SELECTED = 1073744983; // profile icon tapped
    static final int MAX_WAITS = 12;

    private static boolean ignition;
    private static boolean done;
    private static boolean cranked;
    private static boolean timerRunning;
    private static int active;
    private static int waits;

    private static long delay() {
        // Tunable in lsd.sh: -Dmibpatch.drive.delayMs=5000
        try {
            long ms = Long.parseLong(System.getProperty("mibpatch.drive.delayMs", "5000"));
            return ms >= 500L && ms <= 60000L ? ms : 5000L;
        } catch (RuntimeException e) {
            return 5000L;
        }
    }

    private static boolean known(int n) {
        return n >= FIRST_PROFILE && n <= LAST_PROFILE;
    }

    private static void stop(HsmTargetFPA t) {
        if (timerRunning) {
            timerRunning = false;
            t.stopTimer(EV_TIMER);
        }
    }

    private static void schedule(HsmTargetFPA t) {
        if (ignition && !done && !timerRunning && known(active)) {
            timerRunning = true;
            t.startTimer(EV_TIMER, delay(), false);
        }
    }

    static void clamp(HsmTargetFPA t, ClampSignal c) {
        if (!c.isClamp15()) {
            stop(t);
            ignition = false;
            done = false;
            cranked = false;
            waits = 0;
            return;
        }
        ignition = true;
        if (c.isClamp50() && !cranked) {
            // First engine start of this cycle: count the delay from here.
            // Later cranks (start-stop) are ignored.
            cranked = true;
            done = false;
            waits = 0;
            stop(t);
        }
        schedule(t);
    }

    static void profile(HsmTargetFPA t, int n) {
        active = n;
        if (known(n)) {
            schedule(t);
        } else {
            stop(t);
        }
    }

    /** @return true if the event was our timer and is fully handled */
    static boolean event(HsmTargetFPA t, EventGeneric e) {
        int id = e.getReceiverEventId();
        if (id == EV_USER_SELECTED) {
            stop(t);
            done = true;
            return false;
        }
        if (id != EV_TIMER) {
            return false;
        }
        timerRunning = false;
        if (ignition && !done && known(active)) {
            if (t.isHmiIsReady) {
                done = true;
                t.setProfile(active);
            } else if (++waits < MAX_WAITS) {
                schedule(t);
            }
        }
        return true;
    }
}
