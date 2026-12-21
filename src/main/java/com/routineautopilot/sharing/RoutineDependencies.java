package com.routineautopilot.sharing;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RoutineDependencies
{
    public static List<Routine> includeLinkedSubroutines(List<Routine> selected, List<Routine> library)
    {
        Map<String, Routine> routinesById = new HashMap<>();
        for (Routine routine : library)
        {
            routinesById.put(routine.id, routine);
        }
        List<Routine> included = new ArrayList<>();
        Set<String> completed = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (Routine routine : selected)
        {
            include(routine, routinesById, included, completed, visiting);
        }
        return included;
    }

    public static List<RoutineStep> copyExpandedSteps(Routine source, List<Routine> library, com.google.gson.Gson gson)
    {
        List<Routine> dependencies = includeLinkedSubroutines(java.util.Collections.singletonList(source), library);
        Map<String, Routine> routinesById = new HashMap<>();
        for (Routine routine : dependencies)
        {
            routinesById.put(routine.id, routine);
        }
        List<RoutineStep> copied = new ArrayList<>();
        appendCopiedSteps(source, routinesById, copied, gson);
        return copied;
    }

    private static void appendCopiedSteps(Routine routine, Map<String, Routine> routinesById,
        List<RoutineStep> copied, com.google.gson.Gson gson)
    {
        int[] boundaries = new int[routine.steps.size() + 1];
        Map<Integer, RoutineStep> copiedControls = new HashMap<>();
        for (int index = 0; index < routine.steps.size(); index++)
        {
            boundaries[index] = copied.size();
            RoutineStep step = routine.steps.get(index);
            if (step.type == StepType.SUBROUTINE_LINK)
            {
                appendCopiedSteps(routinesById.get(step.linkedSubroutineId), routinesById, copied, gson);
            }
            else
            {
                RoutineStep copy = gson.fromJson(gson.toJson(step), RoutineStep.class);
                copied.add(copy);
                if (step.type == StepType.LOOP || step.type == StepType.BRANCH_CONDITION)
                {
                    copiedControls.put(index, copy);
                }
            }
        }
        boundaries[routine.steps.size()] = copied.size();
        for (Map.Entry<Integer, RoutineStep> control : copiedControls.entrySet())
        {
            int index = control.getKey();
            RoutineStep step = control.getValue();
            if (step.type == StepType.LOOP)
            {
                int start = Math.max(0, index - step.loopBackSteps);
                step.loopBackSteps = boundaries[index] - boundaries[start];
            }
            else
            {
                int end = Math.min(routine.steps.size(), index + 1 + step.skipWhenFalse);
                step.skipWhenFalse = boundaries[end] - boundaries[index + 1];
            }
        }
    }

    private static void include(Routine routine, Map<String, Routine> routinesById, List<Routine> included,
        Set<String> completed, Set<String> visiting)
    {
        if (completed.contains(routine.id))
        {
            return;
        }
        if (!visiting.add(routine.id))
        {
            throw new IllegalArgumentException("Circular subroutine link in " + routine.name + ".");
        }
        included.add(routine);
        for (RoutineStep step : routine.steps)
        {
            if (step.type != StepType.SUBROUTINE_LINK)
            {
                continue;
            }
            Routine linked = routinesById.get(step.linkedSubroutineId);
            if (linked == null || !linked.isSubroutine)
            {
                throw new IllegalArgumentException("Missing linked subroutine in " + routine.name + ".");
            }
            include(linked, routinesById, included, completed, visiting);
        }
        visiting.remove(routine.id);
        completed.add(routine.id);
    }
}
