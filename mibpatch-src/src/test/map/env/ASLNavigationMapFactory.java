package de.vw.mib.asl.api.navigation.map;
import java.lang.reflect.*; import java.util.*;
public class ASLNavigationMapFactory { public static ASLNavigationMapAPI getNavigationMapApi(){ return (ASLNavigationMapAPI)Proxy.newProxyInstance(ASLNavigationMapAPI.class.getClassLoader(),new Class[]{ASLNavigationMapAPI.class},(p,m,a)->{ Field f=Class.forName("de.vw.mib.asl.internal.navigation.map.mainmap.touchgestures.MapTest").getDeclaredField("q"); f.setAccessible(true); ((List)f.get(null)).add(m.getName()); return null; }); } }
