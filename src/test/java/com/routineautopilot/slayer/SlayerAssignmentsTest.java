package com.routineautopilot.slayer;

import org.junit.Test;
import static org.junit.Assert.*;

public class SlayerAssignmentsTest
{
    @Test
    public void onlySuggestsForNewAssignments()
    {
        SlayerAssignments assignments = new SlayerAssignments();
        assertFalse(assignments.isNewAssignment(12, 0, 100, 3, 0));
        assertFalse(assignments.isNewAssignment(12, 0, 99, 3, 0));
        assertFalse(assignments.isNewAssignment(12, 0, 0, 4, 0));
        assertTrue(assignments.isNewAssignment(12, 0, 80, 4, 0));
        assertFalse(assignments.isNewAssignment(12, 0, 79, 4, 0));
    }

    @Test
    public void distinguishesBossAssignmentsAndIgnoresLoginSync()
    {
        SlayerAssignments assignments = new SlayerAssignments();
        assertFalse(assignments.isNewAssignment(98, 1, 20, 3, 0));
        assertTrue(assignments.isNewAssignment(98, 2, 20, 3, 0));
        assignments.reset();
        assertFalse(assignments.isNewAssignment(98, 2, 20, 3, 0));
    }
}
