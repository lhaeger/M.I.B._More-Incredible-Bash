package de.esolutions.fw.comm.asi.ooc.app.impl;
import de.esolutions.fw.comm.asi.ooc.app.IOocApplicationReply; import de.esolutions.fw.comm.core.*; import de.esolutions.fw.comm.core.method.MethodException;
/** Stands in for the on/off controller, with the rule read from ooc: a new request counts only while clamp 15 is on, then holds until "false". */
public class IOocApplicationProxy {
    public static volatile int refuse, failCalls, created, calls, falseCalls; public static volatile boolean crash, clamp15, delay; public static volatile IOocApplicationProxy last;
    private final Proxy proxy; private final int instance;
    public IOocApplicationProxy(int instance, IOocApplicationReply reply) { if (crash) throw new NoClassDefFoundError("test"); if (reply == null) throw new IllegalArgumentException("no reply"); this.instance = instance; created++; last = this; proxy = new Proxy(new ServiceInstanceID("17b8d9e8-c125-4a29-9049-8e3cb4bfef59", instance, null)); }
    public Proxy getProxy() { return proxy; }
    public void setNavigationPowerDelay(boolean on) throws MethodException { if (!proxy.isAlive()) throw new MethodException("not alive"); if (instance != 1) throw new MethodException("wrong instance"); if (failCalls > 0) { failCalls--; throw new MethodException("test"); } calls++; if (!on) falseCalls++; request(on); }
    public static synchronized void request(boolean on) { delay = on && (delay || clamp15); }
}
