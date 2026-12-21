package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.WidgetModalMode;
import org.junit.Test;

import static org.junit.Assert.*;

public class InterfaceClosuresTest
{
    @Test
    public void recordsShopClosureAndRecognizesOlderCloseSteps()
    {
        assertTrue(InterfaceClosures.shouldRecord(InterfaceID.SHOPMAIN, WidgetModalMode.NON_MODAL));
        assertEquals("shop", InterfaceClosures.nameOf(InterfaceID.SHOPMAIN));

        RoutineStep olderStep = new RoutineStep();
        olderStep.type = StepType.WIDGET;
        olderStep.option = "Close";
        assertTrue(InterfaceClosures.isLegacyCloseStep(olderStep));

        olderStep.type = StepType.CLOSE_INTERFACE;
        assertFalse(InterfaceClosures.isLegacyCloseStep(olderStep));
    }
}
