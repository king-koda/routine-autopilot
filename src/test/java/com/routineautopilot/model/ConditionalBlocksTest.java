package com.routineautopilot.model;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.*;

public class ConditionalBlocksTest
{
    @Test
    public void startingConditionWrapsExistingSteps()
    {
        RoutineStep action = new RoutineStep();
        action.type = StepType.NPC;
        List<RoutineStep> steps = new ArrayList<>(List.of(action));
        RoutineCondition condition = new RoutineCondition();

        assertTrue(ConditionalBlocks.setLeadingCondition(steps, condition));
        assertEquals(StepType.IF_CONDITION, steps.get(0).type);
        assertSame(condition, steps.get(0).condition);
        assertSame(action, steps.get(1));
        assertEquals(StepType.END_IF, steps.get(2).type);
        assertTrue(ConditionalBlocks.isBalanced(steps));
    }

    @Test
    public void editingStartingConditionKeepsTheExistingBlock()
    {
        RoutineStep start = new RoutineStep();
        start.type = StepType.IF_CONDITION;
        RoutineStep end = new RoutineStep();
        end.type = StepType.END_IF;
        List<RoutineStep> steps = new ArrayList<>(List.of(start, end));
        RoutineCondition condition = new RoutineCondition();

        assertFalse(ConditionalBlocks.setLeadingCondition(steps, condition));
        assertSame(start, steps.get(0));
        assertSame(end, steps.get(1));
        assertSame(condition, start.condition);
    }
}
