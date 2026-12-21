package com.routineautopilot.conditions;

import com.routineautopilot.model.RoutineCondition;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

public class ConditionEventsTest
{
    @Test
    public void matchesGameMessagesWithoutFormattingAndExpiresThem()
    {
        AtomicLong time = new AtomicLong(1_000);
        ConditionEvents events = new ConditionEvents(time::get);
        events.recordGameMessage("<col=ff0000>You receive a drop.</col>");

        assertTrue(events.hasGameMessage("RECEIVE a drop", 2));
        assertFalse(events.hasGameMessage("", 2));
        time.addAndGet(2_001);
        assertFalse(events.hasGameMessage("receive a drop", 2));
    }

    @Test
    public void matchesOnlyTheSelectedSoundAndClearsOnLogout()
    {
        AtomicLong time = new AtomicLong(1_000);
        ConditionEvents events = new ConditionEvents(time::get);
        events.recordSound(123);
        events.recordGameMessage("Sound 456");

        assertTrue(events.hasSound(123, 1));
        assertFalse(events.hasSound(456, 1));
        events.clear();
        assertFalse(events.hasSound(123, 1));
    }

    @Test
    public void validatesAndCopiesEventConditions()
    {
        RoutineCondition condition = new RoutineCondition();
        condition.kind = RoutineCondition.Kind.GAME_MESSAGE;
        assertFalse(condition.isValid(0));
        condition.message = "You receive";
        condition.withinSeconds = 15;
        assertTrue(condition.isValid(0));
        assertEquals("You receive", condition.copy().message);
        assertEquals(15, condition.copy().withinSeconds);
        condition.withinSeconds = 301;
        assertFalse(condition.isValid(0));
    }
}
