package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;

import static org.junit.Assert.*;

public class SpellWidgetsTest
{
    @Test
    public void identifiesSpellbookWidgetsByInterfaceGroup()
    {
        assertTrue(SpellWidgets.isSpellWidget(InterfaceID.MAGIC_SPELLBOOK << 16 | 12));
        assertFalse(SpellWidgets.isSpellWidget(12 << 16 | 12));
    }

    @Test
    public void recognizesOlderCastStepsWithoutAWidgetId()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.option = "Cast";
        assertTrue(SpellWidgets.isSpellStep(step));
        step.option = "Withdraw";
        assertFalse(SpellWidgets.isSpellStep(step));
    }
}
