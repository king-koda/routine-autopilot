package com.routineautopilot.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class LoopRangeEditsTest
{
    @Test
    public void allowsNestedAndSeparateLoopsButRejectsCrossingOrDuplicateStarts()
    {
        List<RoutineStep> steps = Arrays.asList(action(), action(), action(), loop(3), action(), action());

        assertTrue(LoopRangeEdits.canAddLoop(steps, 1, 2));
        assertTrue(LoopRangeEdits.canAddLoop(steps, 4, 5));
        assertFalse(LoopRangeEdits.canAddLoop(steps, 0, 2));
        assertFalse(LoopRangeEdits.canAddLoop(steps, 1, 4));
    }

    @Test
    public void insertionInsideNestedLoopsPreservesBothStarts()
    {
        RoutineStep outerStart = action();
        RoutineStep innerStart = action();
        RoutineStep innerLoop = loop(1);
        RoutineStep outerLoop = loop(4);
        List<RoutineStep> steps = new ArrayList<>(Arrays.asList(outerStart, innerStart, innerLoop, action(), outerLoop));

        LoopRangeEdits.insertSteps(steps, 2, Collections.singletonList(action()));

        assertSame(innerStart, steps.get(3 - innerLoop.loopBackSteps));
        assertSame(outerStart, steps.get(5 - outerLoop.loopBackSteps));
    }

    @Test
    public void insertionBeforeLoopStartLeavesItsRangeUnchanged()
    {
        RoutineStep start = action();
        RoutineStep marker = loop(1);
        List<RoutineStep> steps = new ArrayList<>(Arrays.asList(start, marker));

        LoopRangeEdits.insertSteps(steps, 0, Collections.singletonList(action()));

        assertEquals(1, marker.loopBackSteps);
        assertSame(start, steps.get(1));
    }

    @Test
    public void deletingTheOnlyStepRemovesItsLoopAndPreservesTheOuterStart()
    {
        RoutineStep outerStart = action();
        RoutineStep innerStart = action();
        RoutineStep innerLoop = loop(1);
        RoutineStep outerLoop = loop(4);
        List<RoutineStep> steps = new ArrayList<>(Arrays.asList(outerStart, innerStart, innerLoop, action(), outerLoop));
        List<Integer> removedIndices = new ArrayList<>();

        LoopRangeEdits.removeStepAndEmptyLoops(steps, 1, removedIndices::add);

        assertEquals(Arrays.asList(1, 1), removedIndices);
        assertSame(outerStart, steps.get(2 - outerLoop.loopBackSteps));
    }

    @Test
    public void reorderingKeepsTheStartAndRejectsMovingTheMarkerBeforeIt()
    {
        RoutineStep start = action();
        RoutineStep middle = action();
        RoutineStep marker = loop(2);
        RoutineStep after = action();
        List<RoutineStep> original = Arrays.asList(start, middle, marker, after);

        assertTrue(LoopRangeEdits.preserveLoopStartsAfterReorder(original, Arrays.asList(start, after, middle, marker)));
        assertEquals(3, marker.loopBackSteps);
        assertFalse(LoopRangeEdits.preserveLoopStartsAfterReorder(Arrays.asList(start, after, middle, marker),
            Arrays.asList(marker, start, middle, after)));
        assertEquals(3, marker.loopBackSteps);
    }

    private RoutineStep action()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WALK;
        return step;
    }

    private RoutineStep loop(int backSteps)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.LOOP;
        step.loopBackSteps = backSteps;
        return step;
    }
}
