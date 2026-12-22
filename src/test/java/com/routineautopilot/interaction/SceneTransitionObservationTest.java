package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import net.runelite.api.GameState;
import org.junit.Test;
import static org.junit.Assert.*;

public class SceneTransitionObservationTest
{
    @Test
    public void requiresLoadingThenLoggedInAfterAnEntranceClick()
    {
        SceneTransitionObservation observation = new SceneTransitionObservation();
        observation.start(true);
        observation.observe(GameState.LOGGED_IN);
        assertFalse(observation.isComplete());

        observation.observe(GameState.LOADING);
        assertFalse(observation.isComplete());
        observation.observe(GameState.LOGGED_IN);
        assertTrue(observation.isComplete());
    }

    @Test
    public void unrelatedSceneLoadsCannotConfirmAnUnarmedOrResetObservation()
    {
        SceneTransitionObservation observation = new SceneTransitionObservation();
        observation.start(true);
        observation.observe(GameState.LOADING);
        observation.start(false);
        observation.observe(GameState.LOGGED_IN);
        observation.observe(GameState.LOADING);
        observation.observe(GameState.LOGGED_IN);
        assertFalse(observation.isComplete());
    }

    @Test
    public void onlyObjectEnterAndExitActionsObserveSceneLoads()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.OBJECT;
        step.option = "Enter";
        assertTrue(MovementActions.isSceneEntrance(step));
        step.option = "Exit";
        assertTrue(MovementActions.isSceneEntrance(step));
        step.option = "Open";
        assertFalse(MovementActions.isSceneEntrance(step));
        step.type = StepType.NPC;
        step.option = "Enter";
        assertFalse(MovementActions.isSceneEntrance(step));
    }
}
