package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.ArrayList;
import java.util.List;

public class UpcomingRoute
{
    public final List<RoutePoint> destinations = new ArrayList<>();
    public RoutineStep interaction;
    public RoutePoint requiredClick;

    static UpcomingRoute from(Routine routine, int stepIndex)
    {
        UpcomingRoute route = new UpcomingRoute();
        if (routine == null)
        {
            return route;
        }
        for (int index = stepIndex; index < routine.steps.size(); index++)
        {
            RoutineStep step = routine.steps.get(index);
            if (index != stepIndex && step.condition != null)
            {
                break;
            }
            if (step.type != StepType.WALK)
            {
                route.interaction = step;
                break;
            }
            if (step.location != null)
            {
                route.destinations.add(step.location);
                if (step.strictWalkClicks && route.requiredClick == null)
                {
                    route.requiredClick = step.location;
                }
            }
            if (step.requiresManualResolution)
            {
                break;
            }
        }
        return route;
    }
}
