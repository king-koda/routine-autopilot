package com.routineautopilot.playback;

import com.routineautopilot.model.ConditionalBlocks;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConditionalBlocksTest
{
    @Test
    public void matchesNestedBlocks()
    {
        List<RoutineStep> steps = Arrays.asList(step(StepType.IF_CONDITION), step(StepType.IF_CONDITION),
            step(StepType.NPC), step(StepType.END_IF), step(StepType.END_IF));

        assertTrue(ConditionalBlocks.isBalanced(steps));
        assertEquals(4, ConditionalBlocks.matchingEnd(steps, 0));
        assertEquals(3, ConditionalBlocks.matchingEnd(steps, 1));
        assertEquals(0, ConditionalBlocks.matchingStart(steps, 4));
        assertEquals(1, ConditionalBlocks.matchingStart(steps, 3));
    }

    @Test
    public void rejectsIncompleteOrReversedBlocks()
    {
        assertFalse(ConditionalBlocks.isBalanced(Arrays.asList(step(StepType.IF_CONDITION), step(StepType.NPC))));
        assertFalse(ConditionalBlocks.isBalanced(Arrays.asList(step(StepType.END_IF), step(StepType.IF_CONDITION))));
    }

    @Test
    public void missingEndPausesPlayback()
    {
        RoutineStep condition = step(StepType.IF_CONDITION);
        com.routineautopilot.model.Routine routine = new com.routineautopilot.model.Routine();
        routine.steps.add(condition);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        assertFalse(guide.prepareCurrentStep(null));
        assertSame(condition, guide.getCurrentStep());
        assertEquals("Missing End If", guide.getConditionStatus());
    }

    private RoutineStep step(StepType type)
    {
        RoutineStep step = new RoutineStep();
        step.type = type;
        return step;
    }
}
