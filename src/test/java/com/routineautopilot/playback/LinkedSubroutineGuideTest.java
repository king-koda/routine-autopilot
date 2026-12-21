package com.routineautopilot.playback;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import org.junit.Test;

import static org.junit.Assert.*;

public class LinkedSubroutineGuideTest
{
    @Test
    public void entersLatestSubroutineAndReturnsToParent()
    {
        Routine parent = routine("parent", false);
        Routine subroutine = routine("child", true);
        RoutineStep link = linkTo(subroutine);
        parent.steps.add(link);
        RoutineStep parentAction = action();
        parent.steps.add(parentAction);
        RoutineStep latestAction = action();
        subroutine.steps.add(latestAction);

        RoutineGuide guide = new RoutineGuide();
        guide.setSubroutineLookup(id -> "child".equals(id) ? subroutine : null);
        guide.start(parent);

        assertTrue(guide.prepareCurrentStep(null));
        assertSame(latestAction, guide.getCurrentStep());
        guide.skipCurrent();
        assertTrue(guide.prepareCurrentStep(null));
        assertSame(parentAction, guide.getCurrentStep());
        assertSame(parent, guide.getRoutine());
    }

    @Test
    public void stopsAtCircularLinksInsteadOfRecursing()
    {
        Routine first = routine("first", true);
        Routine second = routine("second", true);
        first.steps.add(linkTo(second));
        second.steps.add(linkTo(first));
        RoutineGuide guide = new RoutineGuide();
        guide.setSubroutineLookup(id -> "first".equals(id) ? first : second);
        guide.start(first);

        assertFalse(guide.prepareCurrentStep(null));
        assertEquals("Circular subroutine link", guide.getConditionStatus());
    }

    private Routine routine(String id, boolean isSubroutine)
    {
        Routine routine = new Routine();
        routine.id = id;
        routine.isSubroutine = isSubroutine;
        return routine;
    }

    private RoutineStep linkTo(Routine subroutine)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.SUBROUTINE_LINK;
        step.linkedSubroutineId = subroutine.id;
        return step;
    }

    private RoutineStep action()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.OTHER;
        return step;
    }
}
