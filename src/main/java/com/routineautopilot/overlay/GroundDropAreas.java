package com.routineautopilot.overlay;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.coords.WorldPoint;

class GroundDropAreas
{
    private static final int DROP_RADIUS = 3;
    private static final int DEATH_TRACKING_TICKS = 30;
    private static final int NEARBY_PICKUP_RADIUS = 20;

    private final List<RecentDeath> recentDeaths = new ArrayList<>();
    private int currentTick;

    void recordDeath(WorldPoint location)
    {
        if (location != null)
        {
            recentDeaths.add(new RecentDeath(location, currentTick));
        }
    }

    void advanceTick()
    {
        currentTick++;
        recentDeaths.removeIf(death -> currentTick - death.tick > DEATH_TRACKING_TICKS);
    }

    boolean isNearRecentDeath(WorldPoint location)
    {
        return recentDeaths.stream().anyMatch(death -> isWithinRadius(location, death.location, DROP_RADIUS));
    }

    boolean isNearPlayer(WorldPoint location, WorldPoint playerLocation)
    {
        return isWithinRadius(location, playerLocation, NEARBY_PICKUP_RADIUS);
    }

    void clear()
    {
        recentDeaths.clear();
        currentTick = 0;
    }

    private boolean isWithinRadius(WorldPoint location, WorldPoint center, int radius)
    {
        return location != null && center != null && location.getPlane() == center.getPlane()
            && location.distanceTo2D(center) <= radius;
    }

    private static class RecentDeath
    {
        private final WorldPoint location;
        private final int tick;

        private RecentDeath(WorldPoint location, int tick)
        {
            this.location = location;
            this.tick = tick;
        }
    }
}
