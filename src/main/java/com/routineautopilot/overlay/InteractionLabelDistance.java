package com.routineautopilot.overlay;

import net.runelite.api.coords.WorldPoint;

class InteractionLabelDistance
{
    private static final int TARGET_LABEL_DISTANCE = 6;

    static boolean isNearTarget(WorldPoint playerLocation, WorldPoint targetLocation)
    {
        return playerLocation != null && targetLocation != null
            && playerLocation.getPlane() == targetLocation.getPlane()
            && playerLocation.distanceTo(targetLocation) <= TARGET_LABEL_DISTANCE;
    }
}
