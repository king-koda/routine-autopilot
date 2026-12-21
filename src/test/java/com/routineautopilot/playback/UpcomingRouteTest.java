package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class UpcomingRouteTest
{
    @Test
    public void stopsBeforeAnInteractionBeyondAManualWalk()
    {
        Routine routine = new Routine();
        routine.steps.add(walkTo(3200));
        RoutineStep manualWalk = walkTo(3205);
        manualWalk.requiresManualResolution = true;
        routine.steps.add(manualWalk);
        RoutineStep staircase = new RoutineStep();
        staircase.type = StepType.OBJECT;
        routine.steps.add(staircase);

        UpcomingRoute route = UpcomingRoute.from(routine, 0);

        assertEquals(2, route.destinations.size());
        assertNull(route.interaction);
    }

    @Test
    public void keepsWalkingDestinationsBeforeAKillStep()
    {
        Routine routine = new Routine();
        routine.steps.add(walkTo(3200));
        routine.steps.add(walkTo(3210));
        RoutineStep kill = new RoutineStep();
        kill.type = StepType.KILL_NPCS;
        routine.steps.add(kill);

        UpcomingRoute route = UpcomingRoute.from(routine, 0);

        assertEquals(2, route.destinations.size());
        assertSame(kill, route.interaction);
        assertEquals(StepType.WALK, routine.steps.get(0).type);
    }

    @Test
    public void joinsWalkClicksAndStopsAtTheNextInteraction()
    {
        Routine routine = new Routine();
        routine.steps.add(walkTo(3200));
        routine.steps.add(walkTo(3205));
        RoutineStep trade = new RoutineStep();
        trade.type = StepType.NPC;
        routine.steps.add(trade);
        routine.steps.add(walkTo(3210));

        UpcomingRoute route = UpcomingRoute.from(routine, 0);

        assertEquals(2, route.destinations.size());
        assertSame(trade, route.interaction);
    }

    @Test
    public void canAdvanceToALaterWalkTile()
    {
        Routine routine = new Routine();
        routine.steps.add(walkTo(3200));
        routine.steps.add(walkTo(3205));
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        guide.onPosition(new WorldPoint(3205, 3200, 0));

        assertNull(guide.getCurrentStep());
    }

    @Test
    public void keepsTheRouteUntilNearTheFinalWalkingDestination()
    {
        Routine routine = new Routine();
        routine.steps.add(walkTo(3200));
        routine.steps.add(walkTo(3212));
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        guide.onPosition(new WorldPoint(3200, 3200, 0));
        assertEquals(1, guide.getStepIndex());

        guide.onPosition(new WorldPoint(3207, 3200, 0));
        assertNull(guide.getCurrentStep());
    }

    private RoutineStep walkTo(int x)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WALK;
        step.location = new RoutePoint(new WorldPoint(x, 3200, 0));
        return step;
    }
}
