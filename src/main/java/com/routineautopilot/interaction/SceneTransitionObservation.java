package com.routineautopilot.interaction;

import net.runelite.api.GameState;

/** Tracks a scene reload after an entrance click, including instances with reused coordinates. */
public class SceneTransitionObservation
{
    private boolean isWaitingForScene;
    private boolean isLoadingObserved;
    private boolean isComplete;
    private long startedAt;

    public void start(boolean shouldObserve)
    {
        isWaitingForScene = shouldObserve;
        isLoadingObserved = false;
        isComplete = false;
        startedAt = System.currentTimeMillis();
    }

    public void observe(GameState state)
    {
        if (!isWaitingForScene || System.currentTimeMillis() - startedAt > 15000)
        {
            return;
        }
        if (state == GameState.LOADING)
        {
            isLoadingObserved = true;
        }
        else if (state == GameState.LOGGED_IN && isLoadingObserved)
        {
            isComplete = true;
            isWaitingForScene = false;
        }
    }

    public boolean isComplete()
    {
        return isComplete;
    }
}
