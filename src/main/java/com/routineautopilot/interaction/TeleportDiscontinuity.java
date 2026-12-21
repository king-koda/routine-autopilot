package com.routineautopilot.interaction;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.coords.LocalPoint;

/** Samples rendered positions every client tick to distinguish a jump from walking. */
public class TeleportDiscontinuity
{
    // Local coordinates use 128 units per tile. Walking moves a fraction of a tile per tick.
    private static final int JUMP_THRESHOLD = 64;
    private LocalPoint previousPosition;
    private int previousBaseX;
    private int previousBaseY;
    private int previousPlane;

    public void reset()
    {
        previousPosition = null;
    }

    public boolean observe(Client client)
    {
        if (client == null || client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
        {
            reset();
            return false;
        }
        net.runelite.api.WorldView worldView = client.getTopLevelWorldView();
        LocalPoint position = client.getLocalPlayer().getLocalLocation();
        if (position == null || worldView == null)
        {
            reset();
            return false;
        }
        boolean isSameScene = previousPosition != null && previousBaseX == worldView.getBaseX()
            && previousBaseY == worldView.getBaseY() && previousPlane == worldView.getPlane();
        boolean hasJumped = isSameScene && Math.max(Math.abs(position.getX() - previousPosition.getX()),
            Math.abs(position.getY() - previousPosition.getY())) > JUMP_THRESHOLD;
        previousPosition = position;
        previousBaseX = worldView.getBaseX();
        previousBaseY = worldView.getBaseY();
        previousPlane = worldView.getPlane();
        return hasJumped;
    }
}
