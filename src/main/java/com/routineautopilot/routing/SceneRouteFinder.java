package com.routineautopilot.routing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;

public class SceneRouteFinder
{
    private static final int MAX_VISITED_TILES = 12000;

    List<WorldPoint> findPath(WorldView worldView, WorldPoint start, WorldArea target)
    {
        return findPath(worldView, start, target, 1);
    }

    public List<WorldPoint> findPath(WorldView worldView, WorldPoint start, WorldArea target, int goalDistance)
    {
        if (worldView == null || start == null || target == null
            || start.getPlane() != target.getPlane() || worldView.getCollisionMaps() == null)
        {
            return Collections.emptyList();
        }
        Predicate<WorldPoint> isInScene = point ->
        {
            int sceneX = point.getX() - worldView.getBaseX();
            int sceneY = point.getY() - worldView.getBaseY();
            return sceneX > 0 && sceneY > 0
                && sceneX < worldView.getSizeX() - 1 && sceneY < worldView.getSizeY() - 1;
        };
        BiPredicate<WorldPoint, WorldPoint> canMove = (from, to) ->
            from.toWorldArea().canTravelInDirection(worldView, to.getX() - from.getX(), to.getY() - from.getY());
        return findPath(start, target, goalDistance, isInScene, canMove);
    }

    List<WorldPoint> findPath(WorldPoint start, WorldArea target, Predicate<WorldPoint> isInScene,
        BiPredicate<WorldPoint, WorldPoint> canMove)
    {
        return findPath(start, target, 1, isInScene, canMove);
    }

    List<WorldPoint> findPath(WorldPoint start, WorldArea target, int goalDistance,
        Predicate<WorldPoint> isInScene, BiPredicate<WorldPoint, WorldPoint> canMove)
    {
        if (!isInScene.test(start))
        {
            return Collections.emptyList();
        }
        Queue<WorldPoint> pendingTiles = new ArrayDeque<>();
        Map<WorldPoint, WorldPoint> previousTiles = new HashMap<>();
        pendingTiles.add(start);
        previousTiles.put(start, null);
        while (!pendingTiles.isEmpty() && previousTiles.size() < MAX_VISITED_TILES)
        {
            WorldPoint current = pendingTiles.remove();
            if (target.distanceTo(current) == goalDistance)
            {
                return reconstructPath(current, previousTiles);
            }
            for (int offsetX = -1; offsetX <= 1; offsetX++)
            {
                for (int offsetY = -1; offsetY <= 1; offsetY++)
                {
                    if (offsetX == 0 && offsetY == 0)
                    {
                        continue;
                    }
                    WorldPoint neighbor = current.dx(offsetX).dy(offsetY);
                    if (!isInScene.test(neighbor) || (goalDistance > 0 && target.distanceTo(neighbor) == 0)
                        || previousTiles.containsKey(neighbor) || !canMove.test(current, neighbor))
                    {
                        continue;
                    }
                    previousTiles.put(neighbor, current);
                    pendingTiles.add(neighbor);
                }
            }
        }
        return Collections.emptyList();
    }

    private List<WorldPoint> reconstructPath(WorldPoint destination, Map<WorldPoint, WorldPoint> previousTiles)
    {
        List<WorldPoint> path = new ArrayList<>();
        WorldPoint current = destination;
        while (current != null)
        {
            path.add(current);
            current = previousTiles.get(current);
        }
        Collections.reverse(path);
        return path;
    }
}
