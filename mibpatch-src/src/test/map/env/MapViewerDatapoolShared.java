package de.vw.mib.asl.internal.navigation.map.mainmap;
public class MapViewerDatapoolShared { static MapViewerDatapoolShared i=new MapViewerDatapoolShared(); public boolean moved,whileDrag; public static MapViewerDatapoolShared getInstance(){return i;} public void setAutozoomDeactivatedWhileDrag(boolean b){whileDrag=b;} public void setClickInMapMenuActive(boolean b){} }
