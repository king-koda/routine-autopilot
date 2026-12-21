package com.routineautopilot.sharing;

import com.google.gson.Gson;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.*;

public class LinkedSubroutineSharingTest
{
    private final Gson gson = new Gson();

    @Test
    public void exportsDependenciesAndRemapsLinksEvenWhenNamesMatch()
    {
        Routine parent = routine("parent", false);
        Routine child = routine("child", true);
        Routine nested = routine("nested", true);
        parent.steps.add(link(child));
        child.steps.add(link(nested));
        nested.steps.add(action());

        List<Routine> included = RoutineDependencies.includeLinkedSubroutines(
            Collections.singletonList(parent), Arrays.asList(parent, child, nested));
        String code = RoutineShareCodec.exportCollection(included, Collections.emptyList(), gson);
        List<Routine> imported = RoutineShareCodec.importCollection(code, gson).routines;

        assertEquals(3, imported.size());
        assertNotEquals(child.id, imported.get(1).id);
        assertEquals(imported.get(1).id, imported.get(0).steps.get(0).linkedSubroutineId);
        assertEquals(imported.get(2).id, imported.get(1).steps.get(0).linkedSubroutineId);
        assertTrue(imported.get(1).isSubroutine);
    }

    @Test
    public void copyingExpandsNestedLinksIntoIndependentSteps()
    {
        Routine child = routine("child", true);
        Routine nested = routine("nested", true);
        child.steps.add(link(nested));
        nested.steps.add(action());

        List<RoutineStep> copied = RoutineDependencies.copyExpandedSteps(child, Arrays.asList(child, nested), gson);

        assertEquals(1, copied.size());
        assertEquals(StepType.OTHER, copied.get(0).type);
        assertNotSame(nested.steps.get(0), copied.get(0));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsCircularDependencies()
    {
        Routine first = routine("first", true);
        Routine second = routine("second", true);
        first.steps.add(link(second));
        second.steps.add(link(first));
        RoutineDependencies.includeLinkedSubroutines(Collections.singletonList(first), Arrays.asList(first, second));
    }

    private Routine routine(String id, boolean isSubroutine)
    {
        Routine routine = new Routine();
        routine.id = id;
        routine.name = "Same name";
        routine.isSubroutine = isSubroutine;
        return routine;
    }

    private RoutineStep link(Routine routine)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.SUBROUTINE_LINK;
        step.linkedSubroutineId = routine.id;
        return step;
    }

    private RoutineStep action()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.OTHER;
        return step;
    }
}
