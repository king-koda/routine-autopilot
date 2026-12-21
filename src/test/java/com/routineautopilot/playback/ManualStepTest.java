package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.*;

public class ManualStepTest
{
    @Test
    public void customNameDoesNotChangeTheRecordedAction()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Talk-to";
        step.target = "Hans";
        step.customName = "Speak with Hans";

        assertEquals("Speak with Hans", step.describe());
        assertEquals("Talk-to", step.option);
        assertEquals("Hans", step.target);

        step.customName = " ";
        assertEquals("Talk-to Hans", step.describe());
    }

    @Test
    public void manualWalkingStepWaitsForExplicitAdvance()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WALK;
        step.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        step.requiresManualResolution = true;
        Routine routine = new Routine();
        routine.steps.add(step);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        guide.onPosition(new WorldPoint(3200, 3200, 0));
        guide.advanceAutomatically();
        assertSame(step, guide.getCurrentStep());

        guide.skipCurrent();
        assertNull(guide.getCurrentStep());
    }

    @Test
    public void optionalWalkingCannotSkipAManualStep()
    {
        Routine routine = new Routine();
        RoutineStep first = new RoutineStep();
        first.type = StepType.WALK;
        first.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        RoutineStep manual = new RoutineStep();
        manual.type = StepType.WALK;
        manual.requiresManualResolution = true;
        manual.location = new RoutePoint(new WorldPoint(3201, 3200, 0));
        RoutineStep last = new RoutineStep();
        last.type = StepType.WALK;
        last.location = new RoutePoint(new WorldPoint(3202, 3200, 0));
        routine.steps.add(first);
        routine.steps.add(manual);
        routine.steps.add(last);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        guide.onPosition(new WorldPoint(3202, 3200, 0));
        assertSame(manual, guide.getCurrentStep());
    }
}
