package de.vw.mib.asl.framework.internal.framework;
import java.lang.reflect.*; import de.vw.mib.configuration.ConfigurationManagerDiag;
public class ServiceManager { public static ConfigurationManagerDiag configManagerDiag=(ConfigurationManagerDiag)Proxy.newProxyInstance(ConfigurationManagerDiag.class.getClassLoader(),new Class[]{ConfigurationManagerDiag.class},(p,m,a)->m.getReturnType()==boolean.class?(Object)false:null); }
