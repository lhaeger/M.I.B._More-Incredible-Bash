package de.vw.mib.asl.internal.car.fpa;
import de.vw.mib.genericevents.EventGeneric; import org.dsi.ifc.powermanagement.ClampSignal;
public class DriveTest { static HsmTargetFPA t; static StateWork s; static int fail;
 static void fresh() throws Exception { // new car: clear the helper's state, as after a unit restart
  try { for (java.lang.reflect.Field f : Class.forName("de.vw.mib.asl.internal.car.fpa.ReselectDriveMode").getDeclaredFields()) if (!java.lang.reflect.Modifier.isFinal(f.getModifiers())) { f.setAccessible(true); if (f.getType()==boolean.class) f.setBoolean(null,false); else f.setInt(null,0); } } catch (ClassNotFoundException original) {}
  t=new HsmTargetFPA(); s=new StateWork(t,null,"w",null); }
 static void at(double sec) throws Exception { long to=(long)(sec*1000); while(t.due>=0&&t.due<=to){ t.now=t.due; t.due=-1; s.handle(new EventGeneric(0,0,t.timer)); } t.now=to; }
 static void clamp(double at,boolean c15,boolean c50) throws Exception { at(at); s.dsiPowerManagementUpdateClampSignal(new ClampSignal(true,c15,false,c50),1); }
 static void prof(double at,int n) throws Exception { at(at); s.dsiCarDrivingCharacteristicsUpdateCharismaActiveProfile(n,1); }
 static void tap(double at,int n) throws Exception { at(at); EventGeneric e=new EventGeneric(0,0,1073744983); e.setInt(0,n); s.handle(e); }
 static void check(String name,String want) throws Exception { at(1000+t.now/1000.0); boolean ok=t.sent.toString().equals(want); if(!ok) fail++; System.out.printf("%-4s %-58s sent=%s want=%s%n",ok?"ok":"DIFF",name,t.sent,want); if(t.now>0) { clamp(t.now/1000.0+1,false,false); } }
 public static void main(String[] a) throws Exception {
  fresh(); clamp(0,true,false); prof(1,7); clamp(2,true,true); clamp(3,true,false); prof(4,7); check("normal start in Individual","[7@7.0]");
  fresh(); prof(1,7); clamp(2,true,false); check("profile reported before ignition signal","[7@7.0]");
  fresh(); clamp(0,true,false); prof(1,2); check("start in Normal: Normal again","[2@6.0]");
  fresh(); clamp(0,true,true); prof(1,5); check("start in Eco: Eco again","[5@6.0]");
  fresh(); clamp(0,true,true); prof(1,3); check("start in Sport (Dynamic): Sport again","[3@6.0]");
  fresh(); clamp(0,true,true); prof(1,1); check("start in Comfort: Comfort again","[1@6.0]");
  fresh(); clamp(0,true,false); prof(1,7); prof(3,5); check("car reports Eco before the delay ended: Eco again","[5@6.0]");
  fresh(); clamp(0,true,true); prof(1,255); check("no profile reported yet (255): nothing","[]");
  fresh(); clamp(0,true,true); prof(1,13); check("unknown profile number: nothing","[]");
  fresh(); clamp(0,true,true); prof(1,255); prof(2,5); check("255 first, then Eco: Eco again","[5@7.0]");
  fresh(); clamp(0,true,true); prof(1,5); prof(3,255); check("Eco, then 255 before the delay ended: nothing","[]");
  fresh(); clamp(0,true,false); prof(1,7); tap(2,7); prof(2.1,7); check("driver taps Individual first: only the tap","[7@2.0]");
  fresh(); clamp(0,true,true); prof(1,7); at(10); tap(20,6); prof(20.2,6); tap(30,7); prof(30.2,7); check("driver changes later: no extra commands","[7@6.0, 6@20.0, 7@30.0]");
  fresh(); clamp(0,true,true); prof(1,7); clamp(60,true,true); clamp(61,true,false); check("start-stop restart in traffic: not repeated","[7@6.0]");
  fresh(); clamp(0,true,false); prof(0,7); at(20); clamp(30,true,true); clamp(31,true,false); check("ignition on 30 s before engine start: sent again","[7@5.0, 7@35.0]");
  fresh(); clamp(0,true,true); prof(0,7); at(100); clamp(100,false,false); clamp(200,true,true); check("second trip: once per ignition cycle","[7@5.0, 7@205.0]");
  fresh(); clamp(0,true,false); prof(0,7); clamp(2,false,false); check("ignition off before the delay ended","[]");
  System.out.println(fail+" differences from the wanted behaviour"); } }
