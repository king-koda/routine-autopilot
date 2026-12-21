package com.routineautopilot.interaction;

import net.runelite.api.Client;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;

public class SceneSelection
{
    public static Tile selectedTile(Client client)
    {
        WorldView worldView = client.getTopLevelWorldView();
        return worldView == null ? null : worldView.getSelectedSceneTile();
    }
}
