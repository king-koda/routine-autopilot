package com.routineautopilot.overlay;

import com.routineautopilot.interaction.InventoryActions;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;

import static org.junit.Assert.*;

public class InventoryHighlightTest
{
    @Test
    public void onlyRecognizesExplicitBankItemActions()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Climb-up";
        assertEquals(-1, InventoryActions.getItemId(step));
        assertFalse(InventoryActions.isBankAction(step));

        step.type = StepType.WIDGET;
        step.widgetId = InterfaceID.Bankmain.ITEMS;
        step.widgetItemId = 2347;
        step.option = "Withdraw-1";
        assertTrue(InventoryActions.isBankAction(step));

        step.option = "Close";
        assertFalse(InventoryActions.isBankAction(step));
    }
}
