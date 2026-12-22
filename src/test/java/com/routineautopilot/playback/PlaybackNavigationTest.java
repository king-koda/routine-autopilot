package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.*;

public class PlaybackNavigationTest
{
    @Test
    public void jumpingToEndIfAutomaticallyContinuesPastNestedEndMarkers()
    {
        RoutineStep outerIf = new RoutineStep();
        outerIf.type = StepType.IF_CONDITION;
        RoutineStep innerIf = new RoutineStep();
        innerIf.type = StepType.IF_CONDITION;
        RoutineStep innerEnd = new RoutineStep();
        innerEnd.type = StepType.END_IF;
        RoutineStep outerEnd = new RoutineStep();
        outerEnd.type = StepType.END_IF;
        RoutineStep next = walk(3210);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(outerIf, innerIf, innerEnd, outerEnd, next));

        guide.navigateToStep(2);
        assertSame(next, guide.getCurrentStep());
        assertTrue(guide.prepareCurrentStep(null));
        assertSame(next, guide.getCurrentStep());
    }

    @Test
    public void jumpingToFinalEndIfFinishesTheRoutine()
    {
        RoutineStep end = new RoutineStep();
        end.type = StepType.END_IF;
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(walk(3200), end));

        guide.navigateToStep(1);

        assertNull(guide.getCurrentStep());
    }

    @Test
    public void previousDoesNotTreatOldLocationAsATeleport()
    {
        RoutineStep walk = walk(3000);
        RoutineStep npc = new RoutineStep();
        npc.type = StepType.NPC;
        npc.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        RoutineStep last = new RoutineStep();
        last.type = StepType.NPC;
        Routine routine = routine(walk, npc, last);
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine, 2);
        guide.onPosition(new WorldPoint(3000, 3200, 0));

        guide.previous();
        guide.previous();
        guide.onPosition(new WorldPoint(3200, 3200, 0));

        assertSame(walk, guide.getCurrentStep());
    }

    @Test
    public void jumpClearsPendingMovementAndDoesNotSkipAnExactClick()
    {
        RoutineStep first = walk(3200);
        first.strictWalkClicks = true;
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(first, walk(3210)));
        assertTrue(guide.acceptWalkingClick(first.location.toWorldPoint()));

        guide.jumpToStep(0);
        guide.onPosition(first.location.toWorldPoint());

        assertSame(first, guide.getCurrentStep());
        assertFalse(guide.isWaitingForAction());
    }

    @Test
    public void clickingAnExactTileCannotSkipAConditionalWalk()
    {
        RoutineStep first = walk(3200);
        first.condition = new RoutineCondition();
        RoutineStep second = walk(3205);
        second.strictWalkClicks = true;
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine(first, second), 0);

        assertFalse(guide.acceptWalkingClick(second.location.toWorldPoint()));
        assertSame(first, guide.getCurrentStep());
    }

    @Test
    public void deletingBeforeCurrentStepKeepsTheSameActionSelected()
    {
        RoutineStep current = new RoutineStep();
        current.type = StepType.NPC;
        Routine routine = routine(walk(3200), current, walk(3210));
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine, 1);

        routine.steps.remove(0);
        guide.onStepRemoved(0);

        assertEquals(0, guide.getStepIndex());
        assertSame(current, guide.getCurrentStep());
    }

    private RoutineStep walk(int x)
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WALK;
        step.location = new RoutePoint(new WorldPoint(x, 3200, 0));
        return step;
    }

    private Routine routine(RoutineStep... steps)
    {
        Routine routine = new Routine();
        java.util.Collections.addAll(routine.steps, steps);
        return routine;
    }
}
