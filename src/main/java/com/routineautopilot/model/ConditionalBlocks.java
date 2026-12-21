package com.routineautopilot.model;

import java.util.List;

public class ConditionalBlocks
{
    /** Adds a starting IF around the routine, or updates its existing starting IF. */
    public static boolean setLeadingCondition(List<RoutineStep> steps, RoutineCondition condition)
    {
        if (steps.get(0).type == StepType.IF_CONDITION)
        {
            steps.get(0).condition = condition;
            return false;
        }
        RoutineStep start = new RoutineStep();
        start.type = StepType.IF_CONDITION;
        start.condition = condition;
        RoutineStep end = new RoutineStep();
        end.type = StepType.END_IF;
        steps.add(0, start);
        steps.add(end);
        return true;
    }

    public static boolean hasValidConditions(List<RoutineStep> steps)
    {
        for (RoutineStep step : steps)
        {
            if (step.type == StepType.IF_CONDITION
                && (step.condition == null || !step.condition.isValid(0)))
            {
                return false;
            }
        }
        return true;
    }

    public static int matchingEnd(List<RoutineStep> steps, int ifIndex)
    {
        if (ifIndex < 0 || ifIndex >= steps.size() || steps.get(ifIndex).type != StepType.IF_CONDITION)
        {
            return -1;
        }
        int depth = 0;
        for (int index = ifIndex + 1; index < steps.size(); index++)
        {
            StepType type = steps.get(index).type;
            if (type == StepType.IF_CONDITION)
            {
                depth++;
            }
            else if (type == StepType.END_IF)
            {
                if (depth == 0)
                {
                    return index;
                }
                depth--;
            }
        }
        return -1;
    }

    public static int matchingStart(List<RoutineStep> steps, int endIndex)
    {
        if (endIndex < 0 || endIndex >= steps.size() || steps.get(endIndex).type != StepType.END_IF)
        {
            return -1;
        }
        int depth = 0;
        for (int index = endIndex - 1; index >= 0; index--)
        {
            StepType type = steps.get(index).type;
            if (type == StepType.END_IF)
            {
                depth++;
            }
            else if (type == StepType.IF_CONDITION)
            {
                if (depth == 0)
                {
                    return index;
                }
                depth--;
            }
        }
        return -1;
    }

    public static boolean isBalanced(List<RoutineStep> steps)
    {
        int depth = 0;
        for (RoutineStep step : steps)
        {
            if (step == null || step.type == null)
            {
                return false;
            }
            if (step.type == StepType.IF_CONDITION)
            {
                depth++;
            }
            else if (step.type == StepType.END_IF && --depth < 0)
            {
                return false;
            }
        }
        return depth == 0;
    }
}
