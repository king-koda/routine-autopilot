package com.routineautopilot.overlay;

import com.routineautopilot.interaction.ItemInteractionOutcomes;
import com.routineautopilot.model.RoutineStep;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;

public class GroundItemHighlights
{
    private final Map<TileItem, WorldPoint> items = new IdentityHashMap<>();
    private volatile List<WorldPoint> locations = List.of();
    private volatile int itemId = -1;
    private Scene scene;
    private int baseX;
    private int baseY;
    private int plane;

    public void update(Client client, RoutineStep step)
    {
        WorldView view = client.getTopLevelWorldView();
        if (client.getGameState() != GameState.LOGGED_IN || view == null || view.getScene() == null
            || !ItemInteractionOutcomes.isGroundPickup(step) || step.targetId <= 0)
        {
            clear();
            return;
        }
        Scene currentScene = view.getScene();
        if (itemId == step.targetId && scene == currentScene && baseX == view.getBaseX()
            && baseY == view.getBaseY() && plane == view.getPlane())
        {
            return;
        }
        clear();
        itemId = step.targetId;
        scene = currentScene;
        baseX = view.getBaseX();
        baseY = view.getBaseY();
        plane = view.getPlane();
        Tile[][][] tiles = scene.getTiles();
        if (tiles != null && plane >= 0 && plane < tiles.length && tiles[plane] != null)
        {
            for (Tile[] column : tiles[plane])
            {
                if (column == null)
                {
                    continue;
                }
                for (Tile tile : column)
                {
                    if (tile == null || tile.getGroundItems() == null)
                    {
                        continue;
                    }
                    for (TileItem item : tile.getGroundItems())
                    {
                        addItem(tile, item);
                    }
                }
            }
        }
        publishLocations();
    }

    public void onSpawn(ItemSpawned event)
    {
        if (addItem(event.getTile(), event.getItem()))
        {
            publishLocations();
        }
    }

    public void onDespawn(ItemDespawned event)
    {
        if (items.remove(event.getItem()) != null)
        {
            publishLocations();
        }
    }

    private boolean addItem(Tile tile, TileItem item)
    {
        if (itemId <= 0 || tile == null || item == null || item.getId() != itemId
            || tile.getPlane() != plane || tile.getWorldLocation() == null)
        {
            return false;
        }
        items.put(item, tile.getWorldLocation());
        return true;
    }

    private void publishLocations()
    {
        locations = new ArrayList<>(new LinkedHashSet<>(items.values()));
    }

    public List<WorldPoint> getLocations(int requestedItemId)
    {
        return requestedItemId == itemId ? locations : List.of();
    }

    public void clear()
    {
        itemId = -1;
        scene = null;
        items.clear();
        locations = List.of();
    }
}
