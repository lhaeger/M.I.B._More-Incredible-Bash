package de.vw.mib.asl.internal.system;
import de.esolutions.fw.comm.asi.ooc.app.impl.IOocApplicationProxy; import de.esolutions.fw.comm.core.IProxyConnector;
import java.lang.reflect.Field; import java.lang.reflect.InvocationTargetException; import java.lang.reflect.Method; import org.dsi.ifc.powermanagement.ClampSignal;
/** Drives the patched clamp handling. Everything after the hook needs the whole framework, so its errors are ignored here. */
public class StandbyTest {
    static final int REPEAT = 200; static AslTargetSystemPowerManagementHandling target; static Method handler; static int fail;
    static void fresh() throws Exception { // unit restart
        clamp(false, 1); idle(); IOocApplicationProxy.refuse = IOocApplicationProxy.failCalls = IOocApplicationProxy.created = IOocApplicationProxy.calls = IOocApplicationProxy.falseCalls = 0; IOocApplicationProxy.crash = IOocApplicationProxy.delay = false;
        try { Class<?> h = Class.forName("de.vw.mib.asl.internal.system.LongStandby"); set(h, "controller", null); set(h, "repeatMs", (long) REPEAT); set(h, "connectTimeoutMs", 300L); } catch (ClassNotFoundException original) {}
    }
    static void set(Class<?> c, String name, Object value) throws Exception { Field f = c.getDeclaredField(name); f.setAccessible(true); f.set(null, value); }
    static final de.vw.mib.log4mib.Logger logger = (de.vw.mib.log4mib.Logger) java.lang.reflect.Proxy.newProxyInstance(StandbyTest.class.getClassLoader(), new Class[] {de.vw.mib.log4mib.Logger.class}, (p, m, x) -> {
        if (Boolean.getBoolean("showLog") && x != null) System.out.println("     log " + m.getName() + " " + java.util.Arrays.toString(x));
        Class<?> r = m.getReturnType(); return r == boolean.class ? (Object) Boolean.TRUE : r == int.class ? (Object) 0 : null; });
    static void clamp(boolean on, int valid) throws Exception { if (valid == 1) IOocApplicationProxy.clamp15 = on;
        try { handler.invoke(target, new ClampSignal(true, on, false, false), valid); } catch (InvocationTargetException rest) { if (!(rest.getCause() instanceof NullPointerException)) throw rest; } }
    static int threads() { int n = 0; for (Thread t : Thread.getAllStackTraces().keySet()) if (t.getName().equals("mibpatchLongStandby")) n++; return n; }
    static void idle() throws Exception { long end = System.currentTimeMillis() + 5000; while (threads() > 0 && System.currentTimeMillis() < end) Thread.sleep(10); }
    static void rounds(double n) throws Exception { Thread.sleep((long) (n * REPEAT)); }
    static void check(String name, boolean delay, int threads, boolean more) {
        boolean ok = IOocApplicationProxy.delay == delay && threads() == threads && more && IOocApplicationProxy.falseCalls == 0; if (!ok) fail++;
        System.out.printf("%-4s %-62s delay=%b want=%b threads=%d want=%d calls=%d connections=%d%n", ok ? "ok" : "DIFF", name, IOocApplicationProxy.delay, delay, threads(), threads, IOocApplicationProxy.calls, IOocApplicationProxy.created); }
    public static void main(String[] a) throws Exception {
        handler = AslTargetSystemPowerManagementHandling.class.getMethod("dsiPowerManagementUpdateClampSignal", ClampSignal.class, int.class);
        Field u = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe"); u.setAccessible(true);
        target = (AslTargetSystemPowerManagementHandling) ((sun.misc.Unsafe) u.get(null)).allocateInstance(AslTargetSystemPowerManagementHandling.class);
        Field l = target.getClass().getDeclaredField("systemLogger"); l.setAccessible(true); l.set(target, new de.vw.mib.asl.internal.system.util.SystemLogger(logger, StandbyTest.class));
        de.esolutions.fw.comm.core.Proxy.setProxyConnector((IProxyConnector) java.lang.reflect.Proxy.newProxyInstance(StandbyTest.class.getClassLoader(), new Class[] {IProxyConnector.class}, (p, m, x) -> {
            if (m.getName().equals("connectProxy")) { de.esolutions.fw.comm.core.Proxy c = (de.esolutions.fw.comm.core.Proxy) x[0]; new Thread(() -> { try { Thread.sleep(50); } catch (InterruptedException e) { return; } if (IOocApplicationProxy.refuse > 0) { IOocApplicationProxy.refuse--; c.getLifecycle().setError(6); } else c.getLifecycle().setAlive(); }).start(); }
            return null; }));
        fresh(); clamp(false, 1); rounds(2); check("unit started without ignition: nothing", false, 0, IOocApplicationProxy.calls == 0);
        fresh(); clamp(true, 0); rounds(2); check("invalid signal: nothing", false, 0, IOocApplicationProxy.calls == 0);
        fresh(); clamp(true, 1); rounds(3.5); check("ignition on: requested and repeated", true, 1, IOocApplicationProxy.calls >= 3 && IOocApplicationProxy.created == 1);
        clamp(true, 1); clamp(true, 1); rounds(1); check("more signals with ignition on: still one thread", true, 1, true);
        clamp(false, 1); rounds(2); int c = IOocApplicationProxy.calls; rounds(3); check("ignition off: delay stays, requests end", true, 0, IOocApplicationProxy.calls == c);
        clamp(true, 1); rounds(1.5); clamp(false, 1); rounds(2); check("second stop without a boot: same connection", true, 0, IOocApplicationProxy.created == 1 && IOocApplicationProxy.calls > c);
        fresh(); clamp(true, 1); rounds(1.5); IOocApplicationProxy.request(false); rounds(1.5); check("navigation sends false after the boot: requested again", true, 1, true);
        fresh(); clamp(true, 1); rounds(0.5); for (int i = 0; i < 20; i++) { clamp(false, 1); clamp(true, 1); } rounds(1.5); check("ignition switched quickly: one thread goes on", true, 1, true);
        fresh(); clamp(true, 1); rounds(1.5); IOocApplicationProxy.last.getProxy().getLifecycle().setDead(); IOocApplicationProxy.request(false); rounds(2.5); check("connection lost: connects again", true, 1, IOocApplicationProxy.created == 2);
        fresh(); IOocApplicationProxy.refuse = 2; clamp(true, 1); rounds(4.5); check("controller refuses twice: third attempt works", true, 1, IOocApplicationProxy.created == 3);
        fresh(); IOocApplicationProxy.failCalls = 1; clamp(true, 1); rounds(2.5); check("first call fails: sent again", true, 1, IOocApplicationProxy.created == 1);
        fresh(); IOocApplicationProxy.refuse = 99; clamp(true, 1); rounds(3); clamp(false, 1); rounds(3); check("controller never answers: stock standby, thread ends", false, 0, IOocApplicationProxy.created >= 2);
        fresh(); IOocApplicationProxy.crash = true; clamp(true, 1); rounds(2); check("error in the request: caught, thread ends", false, 0, true);
        IOocApplicationProxy.crash = false; clamp(true, 1); rounds(1.5); check("next signal after that error: works again", true, 1, true);
        System.out.println(fail + " differences from the wanted behaviour"); System.exit(fail == 0 ? 0 : 1);
    }
}
