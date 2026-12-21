package com.routineautopilot.sharing;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;

import static org.junit.Assert.*;

public class RoutineNormalizerTest
{
    @Test
    public void collapsesLegacyShopCloseAndItsSideInterface()
    {
        Routine routine = new Routine();
        RoutineStep closeClick = new RoutineStep();
        closeClick.type = StepType.WIDGET;
        closeClick.option = "Close";
        routine.steps.add(closeClick);
        routine.steps.add(close(InterfaceID.SHOPMAIN));
        routine.steps.add(close(InterfaceID.SHOPSIDE));
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new net.runelite.api.coords.WorldPoint(2800, 3470, 0));
        routine.steps.add(walk);

        RoutineNormalizer.normalize(routine);

        assertEquals(2, routine.steps.size());
        assertEquals(InterfaceID.SHOPMAIN, routine.steps.get(0).interfaceGroupId);
        assertSame(walk, routine.steps.get(1));
    }

    @Test
    public void preservesAnUnpairedCloseClick()
    {
        Routine routine = new Routine();
        RoutineStep closeClick = new RoutineStep();
        closeClick.type = StepType.WIDGET;
        closeClick.option = "Close";
        routine.steps.add(closeClick);

        RoutineNormalizer.normalize(routine);

        assertSame(closeClick, routine.steps.get(0));
    }

    private RoutineStep close(int group)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.CLOSE_INTERFACE;
        step.interfaceGroupId = group;
        return step;
    }
}
