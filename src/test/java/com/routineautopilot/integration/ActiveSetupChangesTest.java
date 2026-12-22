package com.routineautopilot.integration;

import org.junit.Test;
import static org.junit.Assert.*;

public class ActiveSetupChangesTest
{
    @Test
    public void reportsNewSelectionsButIgnoresEditsToTheSameSetup()
    {
        ActiveSetupChanges changes = new ActiveSetupChanges();

        assertEquals("Herb run", changes.observe("Herb run"));
        assertNull(changes.observe("Herb run"));
        assertEquals("Banking", changes.observe("Banking"));
    }

    @Test
    public void closingAndReopeningTheSameSetupReportsItAgain()
    {
        ActiveSetupChanges changes = new ActiveSetupChanges();

        assertEquals("Herb run", changes.observe("Herb run"));
        assertNull(changes.observe(""));
        assertEquals("Herb run", changes.observe("Herb run"));
    }

    @Test
    public void ignoresInvalidMessagesWithoutChangingTheSelection()
    {
        ActiveSetupChanges changes = new ActiveSetupChanges();

        assertEquals("Herb run", changes.observe("Herb run"));
        assertNull(changes.observe(null));
        assertNull(changes.observe(123));
        assertNull(changes.observe("Herb run"));
    }
}
