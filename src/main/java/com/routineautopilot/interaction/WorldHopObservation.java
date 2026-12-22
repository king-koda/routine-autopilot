package com.routineautopilot.interaction;

import net.runelite.api.GameState;
import net.runelite.api.gameval.InterfaceID;

public class WorldHopObservation
{
    private int startingWorld;

    public boolean observe(GameState state, int currentWorld, int targetWorld)
    {
        if (state != GameState.LOGGED_IN || currentWorld <= 0)
        {
            return false;
        }
        if (startingWorld == 0)
        {
            startingWorld = currentWorld;
            return false;
        }
        return currentWorld != startingWorld && (targetWorld == 0 || currentWorld == targetWorld);
    }

    public void reset()
    {
        startingWorld = 0;
    }

    public static boolean isWorldSwitcherWidget(int widgetId)
    {
        int group = widgetId >>> 16;
        return group == InterfaceID.WORLDSWITCHER || group == InterfaceID.WORLDSWITCHER_FILTER
            || group == InterfaceID.WORLDSWITCHER_OPTIONS || group == InterfaceID.EHC_WORLDHOP;
    }
}
