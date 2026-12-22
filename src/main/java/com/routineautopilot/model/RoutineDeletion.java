package com.routineautopilot.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class RoutineDeletion
{
    public static List<Routine> findRemainingReferences(List<Routine> routines, Set<String> deletedIds)
    {
        List<Routine> references = new ArrayList<>();
        for (Routine routine : routines)
        {
            if (deletedIds.contains(routine.id))
            {
                continue;
            }
            boolean hasDeletedLink = routine.steps.stream().anyMatch(step ->
                step.type == StepType.SUBROUTINE_LINK && deletedIds.contains(step.linkedSubroutineId));
            if (hasDeletedLink)
            {
                references.add(routine);
            }
        }
        return references;
    }
}
