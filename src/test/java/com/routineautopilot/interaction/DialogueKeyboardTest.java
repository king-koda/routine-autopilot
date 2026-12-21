package com.routineautopilot.interaction;

import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class DialogueKeyboardTest
{
    @Test
    public void mapsNumberKeysToTheVisibleChoices()
    {
        DialogueKeyboard.Snapshot snapshot = new DialogueKeyboard.Snapshot(
            Arrays.asList("Yes, please.", "No, thanks."), 123, "dialogue");

        assertEquals("Yes, please.", snapshot.select(KeyEvent.VK_1).choice);
        assertEquals("No, thanks.", snapshot.select(KeyEvent.VK_2).choice);
        assertNull(snapshot.select(KeyEvent.VK_3));
        assertNull(snapshot.select(KeyEvent.VK_SPACE));
    }

    @Test
    public void recognisesSpaceForContinuePrompts()
    {
        DialogueKeyboard.Snapshot snapshot = new DialogueKeyboard.Snapshot(Collections.emptyList(), 123, "dialogue");

        assertTrue(snapshot.select(KeyEvent.VK_SPACE).isContinue);
        assertNull(snapshot.select(KeyEvent.VK_A));
    }
}
