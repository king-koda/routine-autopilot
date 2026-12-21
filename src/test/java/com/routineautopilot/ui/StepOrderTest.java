package com.routineautopilot.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import com.routineautopilot.model.ConditionalBlocks;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import org.junit.Test;
import static org.junit.Assert.*;

public class StepOrderTest
{
    @Test
    public void movesAnExistingStepIntoAnEmptyIfBlock()
    {
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        RoutineStep condition = new RoutineStep();
        condition.type = StepType.IF_CONDITION;
        RoutineStep end = new RoutineStep();
        end.type = StepType.END_IF;
        List<RoutineStep> steps = new ArrayList<>(Arrays.asList(walk, condition, end));

        assertEquals(1, StepOrder.move(steps, 0, 2));
        assertEquals(Arrays.asList(condition, walk, end), steps);
        assertTrue(ConditionalBlocks.isBalanced(steps));
    }

    @Test
    public void movesStepAfterTarget()
    {
        List<String> steps = new ArrayList<>(Arrays.asList("Walk", "Talk", "Bank"));

        assertEquals(2, StepOrder.move(steps, 0, 3));
        assertEquals(Arrays.asList("Talk", "Bank", "Walk"), steps);
    }

    @Test
    public void movesStepBeforeTarget()
    {
        List<String> steps = new ArrayList<>(Arrays.asList("Walk", "Talk", "Bank"));

        assertEquals(0, StepOrder.move(steps, 2, 0));
        assertEquals(Arrays.asList("Bank", "Walk", "Talk"), steps);
    }

    @Test
    public void ignoresInvalidOrUnchangedPositions()
    {
        List<String> steps = new ArrayList<>(Arrays.asList("Walk", "Talk"));

        assertEquals(-1, StepOrder.move(steps, 0, 1));
        assertEquals(-1, StepOrder.move(steps, 2, 0));
        assertEquals(-1, StepOrder.move(steps, 0, 3));
        assertEquals(Arrays.asList("Walk", "Talk"), steps);
    }
}
