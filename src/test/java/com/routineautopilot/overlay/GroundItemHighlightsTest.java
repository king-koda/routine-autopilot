package com.routineautopilot.overlay;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import org.junit.Test;

import static org.junit.Assert.*;

public class GroundItemHighlightsTest
{
    @Test
    public void tracksOnlyMatchingVisibleDropsAndRemovesDespawnedItems()
    {
        WorldPoint location = new WorldPoint(3200, 3200, 0);
        TileItem first = item(123);
        TileItem second = item(123);
        TileItem other = item(456);
        List<TileItem> groundItems = new ArrayList<>(List.of(first));
        Tile tile = stub(Tile.class, method ->
        {
            switch (method)
            {
                case "getPlane": return 0;
                case "getWorldLocation": return location;
                case "getGroundItems": return groundItems;
                default: return null;
            }
        });
        Scene scene = stub(Scene.class, method -> "getTiles".equals(method) ? new Tile[][][]{{{tile}}} : null);
        WorldView view = stub(WorldView.class, method ->
        {
            switch (method)
            {
                case "getScene": return scene;
                case "getBaseX":
                case "getBaseY":
                case "getPlane": return 0;
                default: return null;
            }
        });
        Client client = stub(Client.class, method ->
        {
            if ("getGameState".equals(method)) return GameState.LOGGED_IN;
            if ("getTopLevelWorldView".equals(method)) return view;
            return null;
        });
        RoutineStep step = new RoutineStep();
        step.type = StepType.GROUND_ITEM;
        step.option = "Take";
        step.targetId = 123;

        GroundItemHighlights highlights = new GroundItemHighlights();
        highlights.update(client, step, false);
        assertEquals(List.of(location), highlights.getLocations(123));
        highlights.onSpawn(new ItemSpawned(tile, second));
        highlights.onSpawn(new ItemSpawned(tile, other));
        highlights.onDespawn(new ItemDespawned(tile, first));
        assertEquals(List.of(location), highlights.getLocations(123));
        assertTrue(highlights.getLocations(456).isEmpty());
        highlights.onDespawn(new ItemDespawned(tile, second));
        assertTrue(highlights.getLocations(123).isEmpty());
        highlights.clear();
        highlights.onSpawn(new ItemSpawned(tile, first));
        assertTrue(highlights.getLocations(123).isEmpty());
    }

    private TileItem item(int id)
    {
        return stub(TileItem.class, method -> "getId".equals(method) ? id : null);
    }

    @Test
    public void prefersMatchingItemsNearRecentNpcDeaths()
    {
        WorldPoint deathLocation = new WorldPoint(3200, 3200, 0);
        WorldPoint otherLocation = new WorldPoint(3210, 3200, 0);
        Tile dropTile = tileAt(deathLocation, new ArrayList<>(List.of(item(123))));
        Tile otherTile = tileAt(otherLocation, new ArrayList<>(List.of(item(123))));
        Scene scene = stub(Scene.class, method -> "getTiles".equals(method)
            ? new Tile[][][]{{{dropTile, otherTile}}} : null);
        WorldView view = stub(WorldView.class, method ->
        {
            if ("getScene".equals(method)) return scene;
            if ("getBaseX".equals(method) || "getBaseY".equals(method) || "getPlane".equals(method)) return 0;
            return null;
        });
        Client client = stub(Client.class, method ->
        {
            if ("getGameState".equals(method)) return GameState.LOGGED_IN;
            if ("getTopLevelWorldView".equals(method)) return view;
            return null;
        });
        RoutineStep step = new RoutineStep();
        step.type = StepType.GROUND_ITEM;
        step.option = "Take";
        step.targetId = 123;

        GroundItemHighlights highlights = new GroundItemHighlights();
        highlights.onNpcDeath(deathLocation);
        highlights.update(client, step, true);
        assertEquals(List.of(deathLocation), highlights.getLocations(123));
        highlights.update(client, step, false);
        assertEquals(2, highlights.getLocations(123).size());
        highlights.update(client, step, true);
        for (int tick = 0; tick < 31; tick++)
        {
            highlights.update(client, step, true);
        }
        assertEquals(2, highlights.getLocations(123).size());
    }

    private Tile tileAt(WorldPoint location, List<TileItem> items)
    {
        return stub(Tile.class, method ->
        {
            if ("getPlane".equals(method)) return location.getPlane();
            if ("getWorldLocation".equals(method)) return location;
            if ("getGroundItems".equals(method)) return items;
            return null;
        });
    }

    private <T> T stub(Class<T> type, Function<String, Object> answer)
    {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
            (proxy, method, args) -> answer.apply(method.getName())));
    }
}
