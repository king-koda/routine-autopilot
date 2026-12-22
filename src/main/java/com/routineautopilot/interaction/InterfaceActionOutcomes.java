package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import net.runelite.api.gameval.InterfaceID;

public final class InterfaceActionOutcomes
{
    private InterfaceActionOutcomes() {}

    public static int expectedGroup(RoutineStep step)
    {
        if (step == null)
        {
            return -1;
        }
        boolean isSceneInteraction = step.type == StepType.OBJECT || step.type == StepType.NPC;
        if (isSceneInteraction && ("Bank".equalsIgnoreCase(step.option) || "Bank-bank".equalsIgnoreCase(step.option)))
        {
            return InterfaceID.BANKMAIN;
        }
        if (step.type == StepType.NPC && ("Trade".equalsIgnoreCase(step.option) || "Trade with".equalsIgnoreCase(step.option)))
        {
            return InterfaceID.SHOPMAIN;
        }
        return step.resultWidgetGroup > 0 ? step.resultWidgetGroup : -1;
    }
}
