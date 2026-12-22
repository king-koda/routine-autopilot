package com.routineautopilot.overlay;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GroundDropAreasTest
{
    @Test
    public void recognizesDropsWithinThreeTilesOnTheSamePlane()
    {
        GroundDropAreas areas = new GroundDropAreas();
        areas.recordDeath(new WorldPoint(3200, 3200, 0));

        assertTrue(areas.isNearRecentDeath(new WorldPoint(3203, 3197, 0)));
        assertFalse(areas.isNearRecentDeath(new WorldPoint(3204, 3200, 0)));
        assertFalse(areas.isNearRecentDeath(new WorldPoint(3200, 3200, 1)));
    }

    @Test
    public void expiresOldDeathsAndKeepsNearbyPickupFallbackAvailable()
    {
        GroundDropAreas areas = new GroundDropAreas();
        WorldPoint location = new WorldPoint(3200, 3200, 0);
        areas.recordDeath(location);
        for (int tick = 0; tick < 31; tick++)
        {
            areas.advanceTick();
        }

        assertFalse(areas.isNearRecentDeath(location));
        assertTrue(areas.isNearPlayer(location, new WorldPoint(3220, 3200, 0)));
        assertFalse(areas.isNearPlayer(location, new WorldPoint(3221, 3200, 0)));
    }
}
