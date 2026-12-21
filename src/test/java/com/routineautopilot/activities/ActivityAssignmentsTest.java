package com.routineautopilot.activities;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import java.util.Collections;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class ActivityAssignmentsTest
{
    @Test
    public void readsOnlyExplicitHunterTargetMessages()
    {
        assertEquals("Red Chinchompa", ActivityAssignments.readHunterMessage(
            "Your current rumour target is <col=ff0000>red chinchompas</col>."));
        assertNull(ActivityAssignments.readHunterMessage("You catch a red chinchompa."));
        assertNull(ActivityAssignments.readHunterMessage("Your current rumour target is unknown."));
    }

    @Test
    public void linksMatchingRecordedTargetsWithoutDuplicatingThem()
    {
        Routine routine = new Routine();
        RoutineStep step = new RoutineStep();
        step.target = "Tiger shark";

        ActivityAssignments.suggestFromSteps(routine, ActivityType.SAILING_BOUNTY,
            Set.of("Tiger shark"), Collections.singletonList(step));
        ActivityAssignments.suggestFromSteps(routine, ActivityType.SAILING_BOUNTY,
            Set.of("Tiger shark"), Collections.singletonList(step));

        assertTrue(ActivityAssignments.matches(routine, ActivityType.SAILING_BOUNTY, "TIGER SHARK"));
        assertEquals(1, routine.bountyTasks.size());
        assertTrue(routine.tags.contains("sailing"));
        assertFalse(ActivityAssignments.matches(routine, ActivityType.HUNTER_RUMOUR, "Tiger shark"));
    }

    @Test
    public void doesNotLinkUnrelatedRecordedTargets()
    {
        Routine routine = new Routine();
        RoutineStep step = new RoutineStep();
        step.target = "Bank booth";
        ActivityAssignments.suggestFromSteps(routine, ActivityType.HUNTER_RUMOUR,
            Set.of("Herbiboar"), Collections.singletonList(step));

        assertFalse(ActivityAssignments.matches(routine, ActivityType.HUNTER_RUMOUR, "Herbiboar"));
    }
}
