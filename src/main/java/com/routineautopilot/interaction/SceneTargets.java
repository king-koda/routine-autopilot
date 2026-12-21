package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;

public class SceneTargets
{
    public static TileObject findObject(Client client, RoutineStep step)
    {
        if (step.type != StepType.OBJECT || step.location == null)
        {
            return null;
        }
        LocalPoint local = LocalPoint.fromWorld(client, step.location.toWorldPoint());
        if (local == null)
        {
            return null;
        }
        Tile[][][] tiles = client.getTopLevelWorldView().getScene().getTiles();
        int plane = step.location.plane;
        int x = local.getSceneX();
        int y = local.getSceneY();
        if (plane < 0 || plane >= tiles.length || x < 0 || x >= tiles[plane].length
            || y < 0 || y >= tiles[plane][x].length)
        {
            return null;
        }
        Tile tile = tiles[plane][x][y];
        if (tile == null)
        {
            return null;
        }
        if (matches(tile.getWallObject(), step.targetId))
        {
            return tile.getWallObject();
        }
        if (matches(tile.getDecorativeObject(), step.targetId))
        {
            return tile.getDecorativeObject();
        }
        if (matches(tile.getGroundObject(), step.targetId))
        {
            return tile.getGroundObject();
        }
        if (tile.getGameObjects() != null)
        {
            for (GameObject object : tile.getGameObjects())
            {
                if (matches(object, step.targetId))
                {
                    return object;
                }
            }
        }
        return null;
    }

    private static boolean matches(TileObject object, int id)
    {
        return object != null && object.getId() == id;
    }
}
