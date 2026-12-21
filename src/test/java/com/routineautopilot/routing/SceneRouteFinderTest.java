package com.routineautopilot.routing;

import java.util.List;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class SceneRouteFinderTest
{
    @Test
    public void routesAroundBlockedTilesToAnAdjacentNpcTile()
    {
        WorldPoint start = new WorldPoint(10, 10, 0);
        WorldArea npc = new WorldArea(14, 10, 1, 1, 0);
        List<WorldPoint> path = new SceneRouteFinder().findPath(start, npc,
            point -> point.getX() >= 9 && point.getX() <= 15 && point.getY() >= 8 && point.getY() <= 12,
            (from, to) -> !(to.getX() == 12 && to.getY() >= 9 && to.getY() <= 11));

        assertFalse(path.isEmpty());
        assertEquals(start, path.get(0));
        assertEquals(1, npc.distanceTo(path.get(path.size() - 1)));
        assertTrue(path.stream().noneMatch(point ->
            point.getX() == 12 && point.getY() >= 9 && point.getY() <= 11));
    }

    @Test
    public void returnsNoPathWhenTheNpcIsUnreachable()
    {
        WorldPoint start = new WorldPoint(10, 10, 0);
        WorldArea npc = new WorldArea(14, 10, 1, 1, 0);

        assertTrue(new SceneRouteFinder().findPath(start, npc, point -> true,
            (from, to) -> false).isEmpty());
    }
}
