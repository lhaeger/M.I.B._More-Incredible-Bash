package de.vw.mib.asl.internal.navigation.map.mainmap.touchgestures;
import java.lang.reflect.*; import java.util.*; import de.vw.mib.asl.internal.navigation.map.dsi.DSIMapViewerControlVW; import de.vw.mib.asl.internal.navigation.map.mainmap.MapViewerDatapoolShared; import org.dsi.ifc.map.Point;
public class MapTest {
  static boolean followButton; static List<String> q=new ArrayList<>(), log=new ArrayList<>(); static int fail; static boolean patched;
  // Model of MapViewerAutoZoomStateWork: events are processed after the gesture handler returns.
  static void drain(MapViewerTouchgesturesTargetHSM t){ while(!q.isEmpty()){ String e=q.remove(0); boolean moved=e.equals("sendEvMapMainMapMovedByUser"); if(!moved&&!e.equals("sendEvMapMainZoomIndexChanged")) continue; if(!t.datapool.auto||(!moved&&t.datapool.isMapMoved())) continue; t.datapool.auto=false; if(moved) MapViewerDatapoolShared.getInstance().whileDrag=true; t.notifierDSI.setZoomLevel(t.datapool.mainZoom); } }
  static MapViewerTouchgesturesTargetHSM t(){ followButton=false; log.clear(); q.clear(); MapViewerDatapoolShared.getInstance().moved=false; MapViewerDatapoolShared.getInstance().whileDrag=false; final MapViewerTouchgesturesTargetHSM t=new MapViewerTouchgesturesTargetHSM();
    t.notifierDSI.setDsiMapViewerControl((DSIMapViewerControlVW)Proxy.newProxyInstance(MapTest.class.getClassLoader(),new Class[]{DSIMapViewerControlVW.class},(p,m,a)->{ String n=m.getName(); if(n.equals("setMode")) t.datapool.mode=(Integer)a[0]; if(n.equals("setZoomLevel")) t.datapool.zoom=(Float)a[0]; if(n.equals("setHotPoint")){ log.add("hot"+((Point)a[0]).xPos); return null; } if(!n.startsWith("setEnable")) log.add(n+(a==null?"":a[0])); return null; })); return t; }
  static void click(MapViewerTouchgesturesTargetHSM t,int type,int x) throws Exception { t.feed(t.ev(1073742411,type,x,200)); }
  static void pinch(MapViewerTouchgesturesTargetHSM t) throws Exception { t.feed(t.ev(1074841824,300,200,0,100)); t.feed(t.ev(1074841824,300,200,10,200)); click(t,2,300); }
  static void drag(MapViewerTouchgesturesTargetHSM t,boolean release) throws Exception { click(t,0,100); click(t,1,105); click(t,1,140); if(release) click(t,2,140); }
  static void check(String s,MapViewerTouchgesturesTargetHSM t,boolean follow,int zoom){ boolean ok=(t.datapool.mode==1)==follow && followButton==!follow && Math.abs(t.datapool.zoom-zoom)<1; System.out.printf("%-4s %-52s follows=%-5s button=%-5s zoom=%.0f auto=%s %s%n",ok?"ok":"DIFF",s,t.datapool.mode==1,followButton,t.datapool.zoom,t.datapool.auto,log); if(!ok) fail++; }
  public static void main(String[] a) throws Exception { MapViewerTouchgesturesTargetHSM t;
    t=t(); pinch(t); check("pinch while following",t,true,1000); pinch(t); check("second pinch",t,true,500); drag(t,true); check("then drag: hold",t,false,500);
    t=t(); t.datapool.auto=true; pinch(t); check("pinch while following, auto-zoom on",t,true,1000);
    t=t(); drag(t,true); check("drag only: hold",t,false,2000); Thread.sleep(1100); pinch(t); check("later pinch on dragged map: hold",t,false,1000);
    t=t(); drag(t,false); pinch(t); check("first finger lands early, then pinch",t,true,1000);
    t=t(); t.datapool.auto=true; drag(t,false); pinch(t); check("same, auto-zoom on",t,true,1000);
    t=t(); drag(t,true); Thread.sleep(1100); drag(t,false); pinch(t); check("held map, quick drag+pinch: still hold",t,false,1000);
    t=t(); t.datapool.mode=10; t.datapool.normal=false; pinch(t); check("overview map pinch: original behaviour",t,false,1000);
    System.out.println(fail+" differences from the wanted behaviour"); }
}
