package com.routineautopilot.overlay;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import org.junit.Test;

import static org.junit.Assert.*;

public class SceneLabelsTest
{
    @Test
    public void showsTheRequestedNpcAction()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Talk-to";
        step.target = "Shop keeper";
        assertEquals("Talk Shop keeper", SceneLabels.actionText(step));

        step.option = "Pickpocket";
        assertEquals("Pickpocket Shop keeper", SceneLabels.actionText(step));
    }

    @Test
    public void groundPickupInstructionNamesTheItem()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.GROUND_ITEM;
        step.option = "Take";
        step.target = "Big bones";

        assertEquals("Take Big bones", SceneLabels.actionText(step));
    }
}
