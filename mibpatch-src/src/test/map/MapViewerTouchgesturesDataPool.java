package de.vw.mib.asl.internal.navigation.map.mainmap.touchgestures;
import org.dsi.ifc.map.Point;
import de.vw.mib.asl.internal.navigation.map.mainmap.MapViewerDatapoolShared;
public class MapViewerTouchgesturesDataPool {
  public int mode=1, content=0, x,y,zd,zdist=100, mainZoom=5000; public float zoom=2000f, z2; public boolean auto=false, normal=true; Point hp; 
  int getMapMode(){return mode;} int getMainMapContent(){return content;} boolean isMapInMainScreen(){return true;} boolean isMapMoved(){return MapViewerDatapoolShared.getInstance().moved;} void setMapMoved(boolean b){MapViewerDatapoolShared.getInstance().moved=b;}
  boolean isAlternativeRouteMap(){return false;} public boolean isPerspectivePNavOverview(){return false;} boolean isPerspectiveDestinationZoom(){return false;} boolean isAutoZoomMainMap(){return auto;} public boolean isSwitchInProgress(){return false;} 
  float getZoomLevel(){return zoom;} int getZoomListIndex(){return 3;} float getZoomLevelTwoFinger(){return z2;} void setZoomLevelTwoFinger(float f){z2=f;}
  public void setMainMapZoomLevel(int n){mainZoom=n;} void setTwoFingerZoomActive(boolean b){} Point getMainMapHotPoint(){return new Point(400,300);} Point getHotPoint(){return hp;} void setHotPoint(Point p){hp=p;}
  int getTwoFingerX(){return x;} int getTwoFingerY(){return y;} int getTwoFingerZDistance(){return zdist;} void setTwoFingerX(int n){x=n;} void setTwoFingerY(int n){y=n;} void setTwoFingerZDelta(int n){zd=n;} void setTwoFingerZDistance(int n){zdist=n;}
  int ox,oy; int getOneFingerClickX(){return ox;} int getOneFingerClickY(){return oy;} void setOneFingerClickX(int n){ox=n;} void setOneFingerClickY(int n){oy=n;}
}
