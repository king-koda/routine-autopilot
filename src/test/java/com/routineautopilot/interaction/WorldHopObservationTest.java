package com.routineautopilot.interaction;

import net.runelite.api.GameState;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;
import static org.junit.Assert.*;

public class WorldHopObservationTest
{
    @Test
    public void requiresALoggedInWorldDifferentFromTheStartingWorld()
    {
        WorldHopObservation observation = new WorldHopObservation();
        assertFalse(observation.observe(GameState.LOGGED_IN, 301, 0));
        assertFalse(observation.observe(GameState.HOPPING, 302, 0));
        assertFalse(observation.observe(GameState.LOGGED_IN, 301, 0));
        assertTrue(observation.observe(GameState.LOGGED_IN, 302, 0));
    }

    @Test
    public void requiresTheRequestedWorldAndResetsForTheNextStep()
    {
        WorldHopObservation observation = new WorldHopObservation();
        assertFalse(observation.observe(GameState.LOGGED_IN, 301, 304));
        assertFalse(observation.observe(GameState.LOGGED_IN, 302, 304));
        assertTrue(observation.observe(GameState.LOGGED_IN, 304, 304));
        observation.reset();
        assertFalse(observation.observe(GameState.LOGGED_IN, 304, 0));
    }

    @Test
    public void identifiesWorldSwitcherWidgets()
    {
        assertTrue(WorldHopObservation.isWorldSwitcherWidget(InterfaceID.WORLDSWITCHER << 16));
        assertFalse(WorldHopObservation.isWorldSwitcherWidget(InterfaceID.SHOPMAIN << 16));
    }
}
