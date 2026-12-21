package com.routineautopilot.activities;

import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class SailingBountyAssignmentsTest
{
    @Test
    public void doesNotSuggestTasksAlreadyActiveAtLogin()
    {
        SailingBountyAssignments assignments = new SailingBountyAssignments();
        var observation = assignments.observe(new int[]{12, 0}, id -> "Tiger shark");

        assertEquals(Set.of("Tiger shark"), observation.activeTargets);
        assertTrue(observation.newlyAcceptedTargets.isEmpty());
    }

    @Test
    public void suggestsNewlyAcceptedTasksEvenWhenAnotherSlotHasTheSameTarget()
    {
        SailingBountyAssignments assignments = new SailingBountyAssignments();
        assignments.observe(new int[]{12, 0}, id -> "Tiger shark");

        var observation = assignments.observe(new int[]{12, 12}, id -> "Tiger shark");

        assertEquals(Set.of("Tiger shark"), observation.newlyAcceptedTargets);
        assertTrue(assignments.observe(new int[]{12, 12}, id -> "Tiger shark").newlyAcceptedTargets.isEmpty());
    }

    @Test
    public void retriesUnresolvedTasksAndIgnoresRemovedTasks()
    {
        SailingBountyAssignments assignments = new SailingBountyAssignments();
        assignments.observe(new int[]{0, 0}, id -> null);
        assertTrue(assignments.observe(new int[]{15, 16}, id -> null).newlyAcceptedTargets.isEmpty());

        var observation = assignments.observe(new int[]{15, 0}, id -> "Orca");

        assertEquals(Set.of("Orca"), observation.newlyAcceptedTargets);
        assertTrue(assignments.observe(new int[]{0, 0}, id -> null).activeTargets.isEmpty());
    }
}
