package com.routineautopilot.routing;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.coords.WorldPoint;

public class RouteResynchronizer
{
    private static final int NEARBY_DISTANCE = 12;

    public static int findNearbyStep(Routine routine, int currentIndex, WorldPoint location)
    {
        if (routine == null || location == null || currentIndex < 0 || currentIndex >= routine.steps.size())
        {
            return currentIndex;
        }
        if (routine.steps.get(currentIndex).type != StepType.WALK)
        {
            return currentIndex;
        }
        int index = currentIndex;
        while (index < routine.steps.size() && routine.steps.get(index).type == StepType.WALK)
        {
            RoutineStep step = routine.steps.get(index);
            if (step.condition != null || step.requiresManualResolution || step.strictWalkClicks)
            {
                return currentIndex;
            }
            if (isNearby(step.location, location))
            {
                return currentIndex;
            }
            index++;
        }
        if (index >= routine.steps.size())
        {
            return currentIndex;
        }
        RoutineStep next = routine.steps.get(index);
        boolean isInteraction = next.type == StepType.NPC || next.type == StepType.OBJECT;
        if (isInteraction && next.condition == null && !next.requiresManualResolution && isNearby(next.location, location))
        {
            return index;
        }
        return currentIndex;
    }

    private static boolean isNearby(RoutePoint point, WorldPoint location)
    {
        return point != null && point.plane == location.getPlane()
            && point.toWorldPoint().distanceTo(location) <= NEARBY_DISTANCE;
    }
}
