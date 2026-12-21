package com.routineautopilot.conditions;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineStep;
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

    public static Routine.SuggestionTrigger suggestionTrigger(Routine routine)
    {
        if (routine.isSuggestionSilenced)
        {
            return Routine.SuggestionTrigger.NEVER;
        }
        if (routine.suggestionTrigger != null)
        {
            return routine.suggestionTrigger;
        }
        boolean hasLeadingIf = routine.steps != null && !routine.steps.isEmpty()
            && routine.steps.get(0) != null && routine.steps.get(0).type == StepType.IF_CONDITION;
        return routine.suggestWhen != null || hasLeadingIf
            ? Routine.SuggestionTrigger.CONDITION : Routine.SuggestionTrigger.FIRST_ACTION;
    }

    public static RoutineCondition suggestionCondition(Routine routine)
    {
        if (routine == null || routine.isSubroutine || routine.isSuggestionSilenced
            || suggestionTrigger(routine) != Routine.SuggestionTrigger.CONDITION)
        {
            return null;
        }
        if (routine.suggestWhen != null)
        {
            return routine.isSuggestionEnabled ? routine.suggestWhen : null;
        }
        if (routine.steps != null && !routine.steps.isEmpty() && routine.steps.get(0) != null
            && routine.steps.get(0).type == StepType.IF_CONDITION)
        {
            return routine.steps.get(0).condition;
        }
        return null;
    }

    public static boolean usesFirstAction(Routine routine)
    {
        return routine != null && !routine.isSubroutine && !routine.isSuggestionSilenced
            && suggestionTrigger(routine) == Routine.SuggestionTrigger.FIRST_ACTION
            && firstRecordedAction(routine) != null;
    }

    public static RoutineStep firstRecordedAction(Routine routine)
    {
        if (routine == null || routine.steps == null)
        {
            return null;
        }
        for (RoutineStep step : routine.steps)
        {
            if (step == null || step.type == null)
            {
                return null;
            }
            if (step.type == StepType.IF_CONDITION || step.type == StepType.END_IF)
            {
                continue;
            }
            return step;
        }
        return null;
    }

    public void reset()
    {
        previousMatches.clear();
    }
}
