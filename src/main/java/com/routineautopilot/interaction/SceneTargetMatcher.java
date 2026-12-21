package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.RoutineStep;

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;

public class SceneTargetMatcher
{
    public static RoutePoint objectClickLocation(Client client, MenuOptionClicked event)
    {
        WorldView worldView = client.getTopLevelWorldView();
        if (worldView == null || event.getParam0() < 0 || event.getParam1() < 0
            || event.getParam0() >= worldView.getSizeX() || event.getParam1() >= worldView.getSizeY())
        {
            return null;
        }
        return new RoutePoint(WorldPoint.fromScene(worldView, event.getParam0(), event.getParam1(), worldView.getPlane()));
    }

    public static boolean matchesObject(RoutineStep step, int objectId, RoutePoint clickedTile)
    {
        return step.location != null && clickedTile != null && step.targetId == objectId
            && step.location.matches(clickedTile.toWorldPoint());
    }

    static boolean matchesNpc(RoutineStep step, int npcId, WorldPoint location)
    {
        return step.location != null && location != null && step.targetId == npcId
            && step.location.plane == location.getPlane();
    }

    public static NPC findNpc(Client client, RoutineStep step)
    {
        if (step.location == null || client.getTopLevelWorldView() == null)
        {
            return null;
        }
        NPC closest = null;
        int closestDistance = Integer.MAX_VALUE;
        for (NPC npc : client.getTopLevelWorldView().npcs())
        {
            if (npc == null || !matchesNpc(step, npc.getId(), npc.getWorldLocation()))
            {
                continue;
            }
            int distance = step.location.toWorldPoint().distanceTo(npc.getWorldLocation());
            if (distance < closestDistance || (distance == closestDistance && closest != null
                && npc.getIndex() < closest.getIndex()))
            {
                closest = npc;
                closestDistance = distance;
            }
        }
        return closest;
    }

    public static boolean isExpectedNpc(Client client, RoutineStep step, NPC clicked)
    {
        NPC expected = findNpc(client, step);
        return clicked != null && expected != null && clicked.getIndex() == expected.getIndex();
    }

    public static NPC clickedNpc(Client client, MenuOptionClicked event)
    {
        NPC npc = event.getMenuEntry().getNpc();
        return npc != null ? npc : client.getTopLevelWorldView().npcs().byIndex(event.getId());
    }
}
