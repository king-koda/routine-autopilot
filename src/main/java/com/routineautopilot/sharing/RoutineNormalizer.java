package com.routineautopilot.sharing;

import com.routineautopilot.interaction.InterfaceClosures;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.gameval.InterfaceID;

class RoutineNormalizer
{
    static void normalize(Routine routine)
    {
        List<RoutineStep> steps = new ArrayList<>();
        for (RoutineStep step : routine.steps)
        {
            if (step.type == StepType.WALK && step.location == null)
            {
                continue;
            }
            if (InterfaceClosures.isLegacyCloseStep(step))
            {
                // Older recordings also stored the resulting interface closure.
                steps.add(step);
                continue;
            }
            if (step.type == StepType.CLOSE_INTERFACE)
            {
                if (!steps.isEmpty())
                {
                    RoutineStep previous = steps.get(steps.size() - 1);
                    if (InterfaceClosures.isLegacyCloseStep(previous))
                    {
                        steps.remove(steps.size() - 1);
                    }
                    else if (previous.type == StepType.CLOSE_INTERFACE
                        && (previous.interfaceGroupId == step.interfaceGroupId
                            || isPairedInterface(previous.interfaceGroupId, step.interfaceGroupId)))
                    {
                        continue;
                    }
                }
            }
            steps.add(step);
        }
        routine.steps = steps;
        RoutineTags.initialise(routine);
    }

    private static boolean isPairedInterface(int first, int second)
    {
        return (first == InterfaceID.SHOPMAIN && second == InterfaceID.SHOPSIDE)
            || (first == InterfaceID.BANKMAIN && second == InterfaceID.BANKSIDE)
            || (first == InterfaceID.FARMING_TOOLS && second == InterfaceID.FARMING_TOOLS_SIDE);
    }
}
