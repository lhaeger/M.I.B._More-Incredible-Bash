package de.vw.mib.asl.internal.car.fpa;
import java.util.*; import org.dsi.ifc.cardrivingcharacteristics.*;
public class HsmTargetFPA { ArrayList setupSettingsProfile=new ArrayList(), cachingRequests=new ArrayList(); boolean isHmiIsReady,isGTEDetected,isOffraodFpa,cancelByHmi; int displayContent=-1,currentProfile; 
 long now,due=-1; int timer; List<String> sent=new ArrayList<>();
 void setProfile(int n){ sent.add(n+"@"+now/1000.0); } public final void startTimer(int id,long ms,boolean rep){ timer=id; due=now+ms; } public final void stopTimer(int id){ due=-1; }
 boolean isToRequest(int n){return false;} void activeProfile(int n){currentProfile=n;} void requestCharismaList(CharismaListUpdateInfo i){} public boolean isTraceEnabled(){return false;} void sendHMIEvent(int n){} }
