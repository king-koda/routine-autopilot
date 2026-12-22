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
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;
import java.awt.Color;

public class GroundItemHighlights
{
    private final Map<TileItem, Tile> items = new IdentityHashMap<>();
    private final GroundDropAreas dropAreas = new GroundDropAreas();
    private volatile List<WorldPoint> locations = List.of();
    private volatile List<GroundItemHighlight> highlights = List.of();
    private volatile int itemId = -1;
    private Scene scene;
    private int baseX;
    private int baseY;
    private int plane;
    private WorldPoint playerLocation;
    private boolean isPickupAfterCombat;

    public void update(Client client, RoutineStep step, boolean isPickupAfterCombat)
    {
        dropAreas.advanceTick();
        this.isPickupAfterCombat = isPickupAfterCombat;
        WorldView view = client.getTopLevelWorldView();
        if (client.getGameState() != GameState.LOGGED_IN || view == null || view.getScene() == null
            || !ItemInteractionOutcomes.isGroundPickup(step) || step.targetId <= 0)
        {
            clearItems();
            return;
        }
        playerLocation = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
        Scene currentScene = view.getScene();
        if (itemId == step.targetId && scene == currentScene && baseX == view.getBaseX()
            && baseY == view.getBaseY() && plane == view.getPlane())
        {
            publishLocations();
            return;
        }
        clearItems();
        playerLocation = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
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

    public void onNpcDeath(WorldPoint location)
    {
        dropAreas.recordDeath(location);
    }

    private boolean addItem(Tile tile, TileItem item)
    {
        if (itemId <= 0 || tile == null || item == null || item.getId() != itemId
            || tile.getPlane() != plane || tile.getWorldLocation() == null)
        {
            return false;
        }
        items.put(item, tile);
        return true;
    }

    private void publishLocations()
    {
        LinkedHashSet<WorldPoint> nearbyLocations = new LinkedHashSet<>();
        LinkedHashSet<WorldPoint> dropLocations = new LinkedHashSet<>();
        for (Tile tile : items.values())
        {
            WorldPoint location = tile.getWorldLocation();
            if (isPickupAfterCombat && playerLocation != null && !dropAreas.isNearPlayer(location, playerLocation))
            {
                continue;
            }
            nearbyLocations.add(location);
            if (isPickupAfterCombat && dropAreas.isNearRecentDeath(location))
            {
                dropLocations.add(location);
            }
        }
        LinkedHashSet<WorldPoint> selectedLocations = dropLocations.isEmpty() ? nearbyLocations : dropLocations;
        locations = new ArrayList<>(selectedLocations);
        List<GroundItemHighlight> visibleHighlights = new ArrayList<>();
        items.forEach((item, tile) ->
        {
            if (selectedLocations.contains(tile.getWorldLocation()))
            {
                visibleHighlights.add(new GroundItemHighlight(item, tile));
            }
        });
        highlights = visibleHighlights;
    }

    public void drawOutlines(int requestedItemId, ModelOutlineRenderer renderer, Color color)
    {
        if (requestedItemId != itemId)
        {
            return;
        }
        for (GroundItemHighlight highlight : highlights)
        {
            if (highlight.tile.getItemLayer() != null)
            {
                renderer.drawOutline(highlight.tile.getItemLayer(), highlight.item, 2, color, 4);
            }
        }
    }

    public List<WorldPoint> getLocations(int requestedItemId)
    {
        return requestedItemId == itemId ? locations : List.of();
    }

    public void clear()
    {
        clearItems();
        dropAreas.clear();
    }

    private void clearItems()
    {
        itemId = -1;
        scene = null;
        playerLocation = null;
        items.clear();
        locations = List.of();
        highlights = List.of();
    }

    private static class GroundItemHighlight
    {
        private final TileItem item;
        private final Tile tile;

        private GroundItemHighlight(TileItem item, Tile tile)
        {
            this.item = item;
            this.tile = tile;
        }
    }
}
