package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.recording.StepClassifier;

import net.runelite.api.MenuAction;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class RoutineGuideTest
{
    @Test
    public void removingAnEarlierStepKeepsPlaybackOnTheSameAction()
    {
        Routine routine = new Routine();
        routine.steps.add(new RoutineStep());
        RoutineStep current = new RoutineStep();
        routine.steps.add(current);
        RoutineGuide guide = new RoutineGuide();
        guide.startFrom(routine, 1);

        routine.steps.remove(0);
        guide.onStepRemoved(0);

        assertEquals(0, guide.getStepIndex());
        assertSame(current, guide.getCurrentStep());
    }

    @Test
    public void jumpsToAValidStepAndIgnoresInvalidIndexes()
    {
        Routine routine = new Routine();
        routine.steps.add(new RoutineStep());
        RoutineStep destination = new RoutineStep();
        routine.steps.add(destination);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        guide.jumpToStep(1);
        assertSame(destination, guide.getCurrentStep());
        guide.jumpToStep(2);
        assertSame(destination, guide.getCurrentStep());
        guide.jumpToStep(-1);
        assertSame(destination, guide.getCurrentStep());
    }

    @Test
    public void advancesWalkingOnlyAtTheRecordedDestination()
    {
        Routine routine = new Routine();
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        routine.steps.add(walk);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        guide.onPosition(new WorldPoint(3200, 3200, 1));
        assertSame(walk, guide.getCurrentStep());
        guide.onPosition(new WorldPoint(3200, 3200, 0));
        assertNull(guide.getCurrentStep());
    }

    @Test
    public void previousReturnsToTheLastStepWithoutGoingBelowZero()
    {
        Routine routine = new Routine();
        routine.steps.add(new RoutineStep());
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);
        guide.previous();
        assertEquals(0, guide.getStepIndex());
        guide.next();
        assertNull(guide.getCurrentStep());
        guide.previous();
        assertSame(routine.steps.get(0), guide.getCurrentStep());
    }

    @Test
    public void classifiesInteractionsAndIgnoresExamineAndCancel()
    {
        assertEquals(StepType.NPC, StepClassifier.classify(MenuAction.NPC_FIRST_OPTION));
        assertEquals(StepType.OBJECT, StepClassifier.classify(MenuAction.GAME_OBJECT_FIRST_OPTION));
        assertEquals(StepType.WIDGET, StepClassifier.classify(MenuAction.WIDGET_FIRST_OPTION));
        assertFalse(StepClassifier.shouldRecord(MenuAction.EXAMINE_NPC));
        assertFalse(StepClassifier.shouldRecord(MenuAction.CANCEL));
    }
}
