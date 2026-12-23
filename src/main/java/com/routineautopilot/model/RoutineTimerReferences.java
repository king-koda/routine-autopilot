package com.routineautopilot.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Keeps timer references intact when steps are copied into another routine. */
public class RoutineTimerReferences
{
    public static void copyReferencedTimers(List<Routine> sources, List<RoutineStep> copiedSteps, Routine destination)
    {
        Map<String, RoutineTimer> available = new HashMap<>();
        for (Routine source : sources)
        {
            if (source.timers != null)
            {
                for (RoutineTimer timer : source.timers)
                {
                    available.put(timer.id, timer);
                }
            }
        }
        Map<String, RoutineTimer> copies = new HashMap<>();
        for (RoutineStep step : copiedSteps)
        {
            RoutineTimer timer = copyTimer(step.timerId, available, copies, destination);
            if (timer != null)
            {
                step.timerId = timer.id;
                step.timerName = timer.name;
            }
            copyConditionTimers(step.condition, available, copies, destination);
        }
    }

    private static void copyConditionTimers(RoutineCondition condition, Map<String, RoutineTimer> available,
        Map<String, RoutineTimer> copies, Routine destination)
    {
        if (condition == null)
        {
            return;
        }
        RoutineTimer timer = copyTimer(condition.timerId, available, copies, destination);
        if (timer != null)
        {
            condition.timerId = timer.id;
            condition.timerName = timer.name;
        }
        if (condition.children != null)
        {
            for (RoutineCondition child : condition.children)
            {
                copyConditionTimers(child, available, copies, destination);
            }
        }
    }

    private static RoutineTimer copyTimer(String id, Map<String, RoutineTimer> available,
        Map<String, RoutineTimer> copies, Routine destination)
    {
        if (id == null || !available.containsKey(id))
        {
            return null;
        }
        return copies.computeIfAbsent(id, key ->
        {
            RoutineTimer source = available.get(key);
            RoutineTimer copy = new RoutineTimer();
            copy.name = source.name;
            copy.durationSeconds = source.durationSeconds;
            destination.timers.add(copy);
            return copy;
        });
    }

    public static boolean isUsed(Routine routine, String timerId)
    {
        if (usesTimer(routine.suggestWhen, timerId))
        {
            return true;
        }
        for (RoutineStep step : routine.steps)
        {
            if (timerId.equals(step.timerId) || usesTimer(step.condition, timerId))
            {
                return true;
            }
        }
        return false;
    }

    private static boolean usesTimer(RoutineCondition condition, String timerId)
    {
        if (condition == null)
        {
            return false;
        }
        if (timerId.equals(condition.timerId))
        {
            return true;
        }
        return condition.children != null && condition.children.stream().anyMatch(child -> usesTimer(child, timerId));
    }
}
