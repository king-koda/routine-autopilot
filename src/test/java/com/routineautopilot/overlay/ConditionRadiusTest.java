package com.routineautopilot.overlay;

import org.junit.Test;

import static org.junit.Assert.*;

public class ConditionRadiusTest
{
    @Test
    public void radiusUsesTheSameSquareBoundaryAsWorldDistance()
    {
        assertTrue(RoutineOverlay.isConditionRadiusEdge(2, 2, 2));
        assertTrue(RoutineOverlay.isConditionRadiusEdge(-2, 0, 2));
        assertFalse(RoutineOverlay.isConditionRadiusEdge(1, 1, 2));
        assertFalse(RoutineOverlay.isConditionRadiusEdge(3, 0, 2));
    }

    @Test
    public void zeroRadiusMarksOnlyTheSelectedTile()
    {
        assertTrue(RoutineOverlay.isConditionRadiusEdge(0, 0, 0));
        assertFalse(RoutineOverlay.isConditionRadiusEdge(1, 0, 0));
    }
}
