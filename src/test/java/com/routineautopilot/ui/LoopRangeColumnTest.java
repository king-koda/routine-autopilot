package com.routineautopilot.ui;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class LoopRangeColumnTest
{
    @Test
    public void identifiesOnlyTheStartingStepOfEachLoop()
    {
        List<RoutineStep> steps = Arrays.asList(action(), action(), loop(2, 3), action(), loop(4, 2));

        assertTrue(LoopRangeColumn.hasLoopStartingAt(steps, 0));
        assertFalse(LoopRangeColumn.hasLoopStartingAt(steps, 1));
        assertFalse(LoopRangeColumn.hasLoopStartingAt(steps, -1));
    }

    @Test
    public void mapsLoopMarkersToTheirStartingStepsAndCounts()
    {
        List<LoopRangeColumn.LoopRange> ranges = LoopRangeColumn.findRanges(Arrays.asList(
            action(), action(), loop(2, 3), action(), loop(1, 0)), null);

        assertEquals(2, ranges.size());
        assertEquals(0, ranges.get(0).start);
        assertEquals(2, ranges.get(0).end);
        assertEquals(3, ranges.get(0).displayIterations);
        assertEquals(3, ranges.get(1).start);
        assertEquals(0, ranges.get(1).lane);
        assertEquals(0, ranges.get(1).displayIterations);
    }

    @Test
    public void overlappingLoopsUseSeparateLanes()
    {
        List<LoopRangeColumn.LoopRange> ranges = LoopRangeColumn.findRanges(Arrays.asList(
            action(), action(), loop(1, 2), loop(3, 4)), null);

        assertEquals(0, ranges.get(0).lane);
        assertEquals(1, ranges.get(1).lane);
    }

    @Test
    public void ignoresInvalidLoopMarkersAndIncludesTheSelectionPreview()
    {
        LoopRangeColumn.LoopRange preview = new LoopRangeColumn.LoopRange(0, 1, 5);
        List<LoopRangeColumn.LoopRange> ranges = LoopRangeColumn.findRanges(Arrays.asList(
            action(), loop(9, 2)), preview);

        assertEquals(1, ranges.size());
        assertSame(preview, ranges.get(0));
    }

    private RoutineStep action()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WALK;
        return step;
    }

    private RoutineStep loop(int backSteps, int iterations)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.LOOP;
        step.loopBackSteps = backSteps;
        step.loopIterations = iterations;
        return step;
    }
}
