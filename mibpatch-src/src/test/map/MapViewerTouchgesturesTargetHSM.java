package de.vw.mib.asl.internal.navigation.map.mainmap.touchgestures;
import de.vw.mib.genericevents.EventGeneric; import de.vw.mib.genericevents.hsm.*;
public final class MapViewerTouchgesturesTargetHSM extends de.vw.mib.genericevents.AbstractTarget {
  public void gotEvent(EventGeneric e){} public int getDefaultTargetId(){return 0;}
  protected final MapViewerTouchgesturesDataPool datapool=new MapViewerTouchgesturesDataPool(); protected final MapViewerTouchgesturesNotifierDSI notifierDSI=new MapViewerTouchgesturesNotifierDSI(); protected final MapViewerTouchgesturesNotifierModel notifierModel=new MapViewerTouchgesturesNotifierModel();
  HsmState main=new MapViewerTouchgesturesStateMain(this,null,"main",null), drag=new MapViewerTouchgesturesStateOneFingerDrag(this,null,"drag",main), zoom=new MapViewerTouchgesturesStateTwoFingerZoom(this,null,"zoom",main), cur=main;
  static EventGeneric ev(int id,int... p) throws Exception { EventGeneric e=new EventGeneric(0,0,id); for(int i=0;i<p.length;i++) e.setInt(i,p[i]); return e; }
  void go(HsmState n) throws Exception { if(cur!=main) cur.handle(ev(4)); cur=n; if(n!=main){ n.handle(ev(2)); n.handle(ev(3)); } }
  void feed(EventGeneric e) throws Exception { HsmState r=cur.handle(e); if(r!=null) r.handle(e); MapTest.drain(this); }
  void transStateMain() throws Exception {go(main);} void transStateOneFingerDrag() throws Exception {go(drag);} void transStateTwoFingerZoom() throws Exception {go(zoom);} void transStateInit(){} void transStateOneFingerClickInMap(){}
  protected void backupLocationType(){} protected void backupZoomLevel(){ datapool.setMainMapZoomLevel((int)datapool.zoom); } protected boolean isValidPerspectiveForAutozoom(){return datapool.normal;} protected boolean isValidPerspectiveForMapMoved(){return true;}
}
