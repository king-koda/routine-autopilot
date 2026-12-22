package com.routineautopilot.playback;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import org.junit.Test;
import static org.junit.Assert.*;

public class RoutineLoopTest
{
    @Test
    public void nestedLoopRestartsItsPassCountForEachOuterPass()
    {
        RoutineStep first = action();
        RoutineStep inner = action();
        RoutineStep outerEnd = action();
        RoutineStep after = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(first, inner, loop(1, 2), outerEnd, loop(4, 3), after));

        for (int pass = 0; pass < 3; pass++)
        {
            assertSame(first, guide.getCurrentStep());
            guide.next();
            assertSame(inner, guide.getCurrentStep());
            guide.next();
            assertTrue(guide.prepareCurrentStep(null));
            assertSame(inner, guide.getCurrentStep());
            guide.next();
            assertTrue(guide.prepareCurrentStep(null));
            assertSame(outerEnd, guide.getCurrentStep());
            guide.next();
            assertTrue(guide.prepareCurrentStep(null));
        }
        assertSame(after, guide.getCurrentStep());
    }

    @Test
    public void invalidJumpDoesNotResetLoopPasses()
    {
        RoutineStep first = action();
        RoutineStep after = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(first, loop(1, 2), after));
        guide.next();
        assertTrue(guide.prepareCurrentStep(null));
        assertSame(first, guide.getCurrentStep());

        guide.jumpToStep(-1);
        guide.next();
        assertTrue(guide.prepareCurrentStep(null));
        assertSame(after, guide.getCurrentStep());
    }

    @Test
    public void rangeRepeatsUntilTotalPassCountIsReached()
    {
        RoutineStep first = action();
        RoutineStep last = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(first, loop(1, 2), last));

        guide.next();
        assertTrue(guide.prepareCurrentStep(null));
        assertSame(first, guide.getCurrentStep());

        guide.next();
        assertTrue(guide.prepareCurrentStep(null));
        assertSame(last, guide.getCurrentStep());
    }

    @Test
    public void indefiniteRangeReturnsToItsStart()
    {
        RoutineStep first = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(first, loop(1, 0), action()));

        for (int pass = 0; pass < 3; pass++)
        {
            guide.next();
            assertTrue(guide.prepareCurrentStep(null));
            assertSame(first, guide.getCurrentStep());
        }
    }

    @Test
    public void outerLoopRestartsAndCanBeDisabled()
    {
        RoutineStep first = action();
        Routine routine = routine(first, action());
        routine.isLooping = true;
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);
        guide.next();
        guide.next();

        assertTrue(guide.prepareCurrentStep(null));
        assertSame(first, guide.getCurrentStep());

        routine.isLooping = false;
        guide.next();
        guide.next();
        assertFalse(guide.prepareCurrentStep(null));
        assertNull(guide.getCurrentStep());
    }

    @Test
    public void instantaneousInfiniteLoopDoesNotHangPlayback()
    {
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(loop(1, 0)));

        assertFalse(guide.prepareCurrentStep(null));
    }

    private RoutineStep action()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        return step;
    }

    private RoutineStep loop(int steps, int passes)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.LOOP;
        step.loopBackSteps = steps;
        step.loopIterations = passes;
        return step;
    }

    private Routine routine(RoutineStep... steps)
    {
        Routine routine = new Routine();
        java.util.Collections.addAll(routine.steps, steps);
        return routine;
    }
}
