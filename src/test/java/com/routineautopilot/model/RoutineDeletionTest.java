package com.routineautopilot.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import org.junit.Test;
import static org.junit.Assert.*;

public class RoutineDeletionTest
{
    @Test
    public void preventsDeletingSubroutinesUsedByRemainingRoutines()
    {
        Routine subroutine = routine("subroutine");
        Routine parent = routine("parent");
        link(parent, subroutine);

        assertEquals(Collections.singletonList(parent), RoutineDeletion.findRemainingReferences(
            Arrays.asList(parent, subroutine), Collections.singleton(subroutine.id)));
    }

    @Test
    public void permitsDeletingLinkedRoutinesTogether()
    {
        Routine subroutine = routine("subroutine");
        Routine parent = routine("parent");
        link(parent, subroutine);

        assertTrue(RoutineDeletion.findRemainingReferences(Arrays.asList(parent, subroutine),
            new HashSet<>(Arrays.asList(parent.id, subroutine.id))).isEmpty());
    }

    private Routine routine(String id)
    {
        Routine routine = new Routine();
        routine.id = id;
        return routine;
    }

    private void link(Routine parent, Routine subroutine)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.SUBROUTINE_LINK;
        step.linkedSubroutineId = subroutine.id;
        parent.steps.add(step);
    }
}
