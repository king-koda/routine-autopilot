package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.Locale;
import net.runelite.api.coords.WorldPoint;

public class MovementActions
{
    public static boolean isNpcTravel(RoutineStep step)
    {
        if (step.type != StepType.NPC || step.option == null)
        {
            return false;
        }
        String option = step.option.toLowerCase(Locale.ROOT);
        return option.contains("teleport") || option.equals("travel") || option.equals("take-boat")
            || option.equals("charter");
    }

    public static boolean isObjectTransition(RoutineStep step)
    {
        if (step.type != StepType.OBJECT || step.option == null)
        {
            return false;
        }
        String option = step.option.toLowerCase(Locale.ROOT);
        return option.startsWith("climb") || option.startsWith("ascend") || option.startsWith("descend")
            || option.equals("enter") || option.equals("exit") || option.equals("go-up") || option.equals("go-down");
    }

    public static boolean isSceneEntrance(RoutineStep step)
    {
        if (step == null || step.type != StepType.OBJECT || step.option == null)
        {
            return false;
        }
        String option = step.option.toLowerCase(Locale.ROOT);
        return option.equals("enter") || option.equals("exit");
    }

    public static boolean reachedObjectDestination(RoutineStep step, WorldPoint origin, WorldPoint location)
    {
        if (!isObjectTransition(step) || step.location == null || location == null)
        {
            return false;
        }
        if (step.resultLocation != null)
        {
            WorldPoint destination = step.resultLocation.toWorldPoint();
            if (destination.getPlane() != location.getPlane() || destination.distanceTo(location) > 3)
            {
                return false;
            }
            return origin != null && (origin.getPlane() != location.getPlane() || origin.distanceTo(location) > 3);
        }
        String option = step.option.toLowerCase(Locale.ROOT);
        int expectedPlane = step.location.plane;
        if (option.contains("up") || option.startsWith("ascend"))
        {
            expectedPlane++;
        }
        else if (option.contains("down") || option.startsWith("descend"))
        {
            expectedPlane--;
        }
        else
        {
            return false;
        }
        return location.getPlane() == expectedPlane
            && Math.max(Math.abs(location.getX() - step.location.x), Math.abs(location.getY() - step.location.y)) <= 8;
    }
}
