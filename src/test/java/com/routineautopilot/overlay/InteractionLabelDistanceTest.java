package com.routineautopilot.overlay;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class InteractionLabelDistanceTest
{
    @Test
    public void hidesPlayerLabelOnlyWhenNearTheTargetOnTheSamePlane()
    {
        WorldPoint target = new WorldPoint(3200, 3200, 0);
        assertTrue(InteractionLabelDistance.isNearTarget(new WorldPoint(3206, 3206, 0), target));
        assertFalse(InteractionLabelDistance.isNearTarget(new WorldPoint(3207, 3200, 0), target));
        assertFalse(InteractionLabelDistance.isNearTarget(new WorldPoint(3200, 3200, 1), target));
        assertFalse(InteractionLabelDistance.isNearTarget(target, null));
    }
}
