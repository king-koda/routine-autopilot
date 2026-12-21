package com.routineautopilot.model;

import net.runelite.api.coords.WorldPoint;

public class RoutePoint
{
    public int x;
    public int y;
    public int plane;

    public RoutePoint(WorldPoint location)
    {
        x = location.getX();
        y = location.getY();
        plane = location.getPlane();
    }

    public WorldPoint toWorldPoint()
    {
        return new WorldPoint(x, y, plane);
    }

    public boolean matches(WorldPoint location)
    {
        return location != null && x == location.getX() && y == location.getY() && plane == location.getPlane();
    }
}
