package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;

import static org.junit.Assert.*;

public class ShopWidgetsTest
{
    @Test
    public void labelsTheItemAndRequestedQuantity()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.widgetId = InterfaceID.Shopmain.ITEMS;
        step.option = "Buy 5";
        step.target = "Hammer";

        assertTrue(ShopWidgets.isPurchase(step));
        assertEquals("Buy 5 Hammer", ShopWidgets.actionLabel(step));

        step.option = "Buy-1";
        assertEquals("Buy 1 Hammer", ShopWidgets.actionLabel(step));
    }

    @Test
    public void labelsTheQuantityButtonSeparately()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.widgetId = InterfaceID.Shopmain.QUANTITY5;
        step.option = "Buy-5";
        step.target = "";

        assertTrue(ShopWidgets.isQuantitySelection(step));
        assertFalse(ShopWidgets.isPurchase(step));
        assertEquals("Select quantity 5", ShopWidgets.actionLabel(step));
    }
}
