package de.vw.mib.asl.api.navigation.util;
import java.lang.reflect.*;
public class ASLNavigationUtilFactory { static Object px(Class<?> c){ return Proxy.newProxyInstance(c.getClassLoader(),new Class[]{c},(p,m,a)->{ Class<?> r=m.getReturnType(); if(r==boolean.class) return false; if(r==int.class) return 0; return r.isInterface()?px(r):null; }); }
 public static ASLNavigationUtilAPI getNavigationUtilApi(){ return (ASLNavigationUtilAPI)px(ASLNavigationUtilAPI.class);} }
