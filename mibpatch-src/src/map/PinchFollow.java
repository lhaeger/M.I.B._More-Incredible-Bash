package de.vw.mib.asl.internal.navigation.map.mainmap.touchgestures;

import de.vw.mib.asl.framework.internal.framework.AbstractASLHsmTarget;
import de.vw.mib.asl.internal.navigation.map.mainmap.MapViewerDatapoolShared;
import org.dsi.ifc.map.Point;

/**
 * Keeps the main map following the car during a pinch zoom.
 * Called from patched MapViewerTouchgesturesState{TwoFingerZoom,OneFingerDrag}.
 */
final class PinchFollow {
    static final int MODE_POSITION = 1; // DSIMapViewerControl.MAPMODE_POSITIONMAP
    static final int MODE_FREE = 2;     // DSIMapViewerControl.MAPMODE_FREEMAP
    static final int DP_MAP_MOVED = 875;
    /** A pinch starting this soon after a drag began is one gesture whose first finger landed early. */
    static final long EARLY_FINGER_MS = 1000L;

    private static boolean following;
    private static boolean dragLeftFollow;
    private static long dragStart;

    private static boolean isFollowing(MapViewerTouchgesturesTargetHSM t) {
        return t.datapool.getMapMode() == MODE_POSITION && !t.datapool.isMapMoved() && isNormalMap(t);
    }

    private static boolean isNormalMap(MapViewerTouchgesturesTargetHSM t) {
        return t.datapool.isMapInMainScreen() && t.datapool.getMainMapContent() == 0
            && !t.datapool.isAlternativeRouteMap() && t.isValidPerspectiveForAutozoom();
    }

    /** First thing in OneFingerDrag.handleStart(), before the map leaves follow mode. */
    static void dragStarted(MapViewerTouchgesturesTargetHSM t) {
        dragLeftFollow = isFollowing(t);
        dragStart = System.currentTimeMillis();
    }

    /** First thing in TwoFingerZoom.handleStart(). */
    static void begin(MapViewerTouchgesturesTargetHSM t) {
        following = isFollowing(t);
        if (!following && dragLeftFollow && isNormalMap(t)) {
            long age = System.currentTimeMillis() - dragStart;
            if (age >= 0L && age <= EARLY_FINGER_MS) {
                t.notifierDSI.mibpatchSetMode(MODE_POSITION);
                t.datapool.setMapMoved(false);
                MapViewerDatapoolShared.getInstance().setAutozoomDeactivatedWhileDrag(false);
                AbstractASLHsmTarget.writeBooleanToDatapool(DP_MAP_MOVED, false);
                following = true;
            }
        }
        dragLeftFollow = false;
        if (following && t.datapool.isAutoZoomMainMap()) {
            // The pinch switches auto-zoom off, which restores this value: make it the current zoom.
            float zoom = t.datapool.getZoomLevel();
            if (zoom > 0.0f) {
                t.datapool.setMainMapZoomLevel((int) zoom);
            }
        }
    }

    /** Replaces datapool.getMapMode(): reporting FREE skips the original setModeFreeMap(). */
    static int mapMode(MapViewerTouchgesturesDataPool dp) {
        return following ? MODE_FREE : dp.getMapMode();
    }

    /** Replaces notifierDSI.setHotPoint(): the zoom stays centred on the car. */
    static void hotPoint(MapViewerTouchgesturesNotifierDSI dsi, Point p) {
        if (!following) {
            dsi.setHotPoint(p);
        }
    }

    /** Replaces notifierModel.notifyMapMovedTrue(). */
    static void mapMoved(MapViewerTouchgesturesNotifierModel model) {
        if (!following) {
            model.notifyMapMovedTrue();
        }
    }
}
