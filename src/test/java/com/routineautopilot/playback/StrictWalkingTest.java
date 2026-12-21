package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class StrictWalkingTest
{
    @Test
    public void usesTheConfiguredWalkingTolerance()
    {
        Routine routine = new Routine();
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        routine.steps.add(walk);
        RoutineGuide guide = new RoutineGuide(() -> 10);
        guide.startFrom(routine, 0);

        guide.onPosition(new WorldPoint(3210, 3200, 0));
        assertNull(guide.getCurrentStep());
    }

    @Test
    public void skipsOptionalClicksWithinFiveTiles()
    {
        Routine routine = new Routine();
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        routine.steps.add(walk);
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine, 0);

        guide.onPosition(new WorldPoint(3206, 3200, 0));
        assertSame(walk, guide.getCurrentStep());
        guide.onPosition(new WorldPoint(3200, 3200, 1));
        assertSame(walk, guide.getCurrentStep());
        guide.onPosition(new WorldPoint(3205, 3205, 0));
        assertNull(guide.getCurrentStep());
    }

    @Test
    public void nearbyOptionalClicksNeverSkipAnExactClick()
    {
        Routine routine = new Routine();
        for (int offset = 0; offset < 3; offset++)
        {
            RoutineStep walk = new RoutineStep();
            walk.type = StepType.WALK;
            walk.location = new RoutePoint(new WorldPoint(3200 + offset, 3200, 0));
            walk.strictWalkClicks = offset == 1;
            routine.steps.add(walk);
        }
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine, 0);
        guide.onPosition(new WorldPoint(3202, 3200, 0));
        assertSame(routine.steps.get(1), guide.getCurrentStep());
        guide.onPosition(new WorldPoint(3201, 3200, 0));
        assertSame(routine.steps.get(1), guide.getCurrentStep());
    }

    @Test
    public void arrivalAloneDoesNotCompleteARequiredClick()
    {
        Routine routine = new Routine();
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        walk.strictWalkClicks = true;
        routine.steps.add(walk);
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine, 0);

        guide.onPosition(walk.location.toWorldPoint());
        assertSame(walk, guide.getCurrentStep());
        assertFalse(guide.acceptWalkingClick(new WorldPoint(3201, 3200, 0)));
        assertTrue(guide.acceptWalkingClick(walk.location.toWorldPoint()));
        guide.onPosition(walk.location.toWorldPoint());
        assertNull(guide.getCurrentStep());
    }

    @Test
    public void canClickARequiredTileWithoutVisitingEarlierOptionalTiles()
    {
        Routine routine = new Routine();
        RoutineStep optional = new RoutineStep();
        optional.type = StepType.WALK;
        optional.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        routine.steps.add(optional);
        RoutineStep required = new RoutineStep();
        required.type = StepType.WALK;
        required.strictWalkClicks = true;
        required.location = new RoutePoint(new WorldPoint(3205, 3200, 0));
        routine.steps.add(required);
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine, 0);

        assertTrue(guide.acceptWalkingClick(required.location.toWorldPoint()));
        assertSame(required, guide.getCurrentStep());
        guide.onPosition(required.location.toWorldPoint());
        assertNull(guide.getCurrentStep());
    }
}
