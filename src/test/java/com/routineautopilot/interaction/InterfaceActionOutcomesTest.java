package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class InterfaceActionOutcomesTest
{
    @Test
    public void bankBoothExpectsBankEvenWithoutRecordedWidgetGroup()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.OBJECT;
        step.option = "Bank";

        assertEquals(InterfaceID.BANKMAIN, InterfaceActionOutcomes.expectedGroup(step));
    }

    @Test
    public void bankingNpcAlsoExpectsBank()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Bank-bank";

        assertEquals(InterfaceID.BANKMAIN, InterfaceActionOutcomes.expectedGroup(step));
    }

    @Test
    public void unrelatedActionsDoNotExpectBank()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.OBJECT;
        step.option = "Examine";

        assertEquals(-1, InterfaceActionOutcomes.expectedGroup(step));
    }
}
