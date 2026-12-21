package com.routineautopilot.sharing;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class RoutineTagsTest
{
    @Test
    public void suggestsSlayerTagsFromDynamicKillSteps()
    {
        Routine routine = new Routine();
        RoutineStep step = new RoutineStep();
        step.type = StepType.KILL_NPCS;
        step.useSlayerRemaining = true;
        step.target = "Hellhound";
        routine.steps.add(step);

        RoutineTags.initialise(routine);

        assertTrue(routine.tags.contains("slayer"));
        assertTrue(RoutineTags.matchesSlayerTask(routine, "HELLHOUNDS"));
        assertFalse(RoutineTags.matchesSlayerTask(routine, "Abyssal demons"));
    }

    @Test
    public void tagsRecordedAttacksMatchingTheCurrentTask()
    {
        Routine routine = new Routine();
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Attack";
        step.target = "Hellhound";
        routine.steps.add(step);
        RoutineTags.initialise(routine);

        RoutineTags.suggestCurrentSlayerTask(routine, routine.steps, "HELLHOUNDS");

        assertTrue(RoutineTags.matchesSlayerTask(routine, "Hellhounds"));
    }

    @Test
    public void respectsEditedTagsAndTaskNames()
    {
        Routine routine = new Routine();
        routine.tags = RoutineTags.parse(" Slayer, combat, slayer ");
        routine.slayerTasks = Arrays.asList("Black demons");
        assertEquals(2, routine.tags.size());
        assertTrue(RoutineTags.matchesSlayerTask(routine, "BLACK DEMONS"));
        routine.tags.clear();
        assertFalse(RoutineTags.matchesSlayerTask(routine, "Black demons"));
    }
}
