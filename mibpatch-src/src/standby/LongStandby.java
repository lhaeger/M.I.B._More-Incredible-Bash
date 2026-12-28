package de.vw.mib.asl.internal.system;

import de.esolutions.fw.comm.asi.ooc.app.IOocApplicationReply;
import de.esolutions.fw.comm.asi.ooc.app.impl.IOocApplicationProxy;
import de.esolutions.fw.comm.core.method.MethodException;
import de.vw.mib.asl.internal.system.util.SystemLogger;
import org.dsi.ifc.powermanagement.ClampSignal;

/**
 * Asks the unit's on/off controller (ooc) for the longer standby that it otherwise grants only while the
 * navigation reports a power delay: off about 11 minutes after ignition off instead of 1.
 * Called from the patched AslTargetSystemPowerManagementHandling.
 *
 * The controller accepts a new request only while clamp 15 (ignition) is on, then keeps it until someone
 * sends "false" or the unit boots. The navigation sends "false" about 30 s after a boot, so the request is
 * repeated for as long as the ignition is on. "false" is never sent here, to leave a running guidance alone.
 * If a request fails, the unit switches off after 1 minute as before.
 */
final class LongStandby implements Runnable, IOocApplicationReply {
    static final int OOC_INSTANCE = 1; // as registered by libooc_fw.so
    static long repeatMs = 10000L;     // not final: the tests shorten both times
    static long connectTimeoutMs = 3000L;

    private static boolean ignition;
    private static boolean running;
    private static IOocApplicationProxy controller; // used by the request thread only

    private final SystemLogger logger;
    private String lastResult;

    private LongStandby(SystemLogger logger) {
        this.logger = logger;
    }

    static void clampSignal(ClampSignal signal, int valid, SystemLogger logger) {
        if (valid != 1 || !needsThread(signal.clamp15)) {
            return;
        }
        try {
            // In its own thread, because connecting to the controller can take a moment.
            Thread thread = new Thread(new LongStandby(logger), "mibpatchLongStandby");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable e) { // must never disturb the clamp handling that called us
            stopped();
            logger.error("LongStandby: cannot start", e);
        }
    }

    private static synchronized boolean needsThread(boolean ignitionOn) {
        ignition = ignitionOn;
        if (!ignition || running) {
            return false;
        }
        running = true;
        return true;
    }

    /** Decides in one step, so an ignition signal at this moment either keeps the thread or starts a new one. */
    private static synchronized boolean keepRunning() {
        running = ignition;
        return running;
    }

    private static synchronized void stopped() {
        running = false;
    }

    public void run() {
        try {
            while (keepRunning()) {
                report(request());
                Thread.sleep(repeatMs);
            }
        } catch (Throwable e) { // an uncaught error could restart the interface
            stopped();
            logger.error("LongStandby: stopped, standby may stay short", e);
        }
    }

    /** Logs only changes, not every repetition. */
    private void report(String result) {
        if (!result.equals(lastResult)) {
            lastResult = result;
            logger.info("LongStandby: " + result);
        }
    }

    private String request() throws InterruptedException {
        if (!connect()) {
            return "no connection to the on/off controller";
        }
        try {
            controller.setNavigationPowerDelay(true);
            return "longer standby requested";
        } catch (MethodException e) {
            return "request failed: " + e.getMessage();
        }
    }

    private boolean connect() throws InterruptedException {
        if (controller != null && controller.getProxy().isAlive()) {
            return true;
        }
        controller = new IOocApplicationProxy(OOC_INSTANCE, this);
        controller.getProxy().connectAsync();
        if (controller.getProxy().waitUntilAlive(connectTimeoutMs)) {
            return true;
        }
        controller.getProxy().disconnectAsync();
        controller = null;
        return false;
    }

    // Reports of the controller. It sends them only to clients that register for them, which we don't.
    public void updatePowerState(long state) {}
    public void updateShutdownRequest(int request) {}
    public void updateClampSignal(boolean clampS, boolean clamp15, boolean clampX, boolean clamp50) {}
    public void updateVoltageLevel(int level) {}
    public void updateRunMode(int mode) {}
    public void updateCarLockSignal(boolean locked) {}
    public void updatePowerOnPinStatus(boolean on) {}
}
