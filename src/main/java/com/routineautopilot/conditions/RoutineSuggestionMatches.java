package com.routineautopilot.conditions;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.StepType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public class RoutineSuggestionMatches
{
    private Set<String> previousMatches = new HashSet<>();

    public List<Routine> update(List<Routine> routines, Predicate<Routine> matchesCondition)
    {
        List<Routine> matches = new ArrayList<>();
        Set<String> currentMatches = new HashSet<>();
        boolean hasNewMatch = false;
        for (Routine routine : routines)
        {
            RoutineCondition condition = suggestionCondition(routine);
            if (routine.id == null || condition == null || !condition.isValid(0) || !matchesCondition.test(routine))
            {
                continue;
            }
            matches.add(routine);
            currentMatches.add(routine.id);
            hasNewMatch |= !previousMatches.contains(routine.id);
        }
        previousMatches = currentMatches;
        return hasNewMatch ? matches : new ArrayList<>();
    }

    public static RoutineCondition suggestionCondition(Routine routine)
    {
        if (routine == null || routine.isSubroutine || routine.isSuggestionSilenced)
        {
            return null;
        }
        if (routine.suggestWhen != null)
        {
            return routine.isSuggestionEnabled ? routine.suggestWhen : null;
        }
        if (routine.steps != null && !routine.steps.isEmpty() && routine.steps.get(0).type == StepType.IF_CONDITION)
        {
            return routine.steps.get(0).condition;
        }
        return null;
    }

    public static boolean usesFirstAction(Routine routine)
    {
        if (routine == null || routine.isSubroutine || routine.isSuggestionSilenced || routine.suggestWhen != null
            || routine.steps == null || routine.steps.isEmpty())
        {
            return false;
        }
        // An IF remains authoritative even if its condition is incomplete.
        return routine.steps.get(0) != null && routine.steps.get(0).type != StepType.IF_CONDITION;
    }

    public void reset()
    {
        previousMatches.clear();
    }
}
