package com.routineautopilot.conditions;

import com.routineautopilot.interaction.InterfaceClosures;
import com.routineautopilot.model.RoutineCondition;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;

public class ConditionEvaluator
{
    public enum Result { TRUE, FALSE, UNKNOWN }

    public static Result evaluate(RoutineCondition condition, Client client)
    {
        return evaluate(condition, client, null);
    }

    public static Result evaluate(RoutineCondition condition, Client client, ConditionEvents events)
    {
        return evaluate(condition, client, events, null);
    }

    public static Result evaluate(RoutineCondition condition, Client client, ConditionEvents events,
        com.routineautopilot.playback.RoutineTimers timers)
    {
        if (condition == null || !condition.isValid(0) || client == null
            || client.getGameState() != GameState.LOGGED_IN)
        {
            return Result.UNKNOWN;
        }
        if (condition.isGroup())
        {
            return evaluateGroup(condition, client, events, timers);
        }
        if (condition.kind == RoutineCondition.Kind.TIMER_FINISHED)
        {
            Integer remaining = timers == null ? null : timers.remainingSeconds(condition.timerId);
            return remaining == null ? Result.UNKNOWN : remaining == 0 ? Result.TRUE : Result.FALSE;
        }
        if (condition.kind == RoutineCondition.Kind.GAME_MESSAGE || condition.kind == RoutineCondition.Kind.SOUND_PLAYED)
        {
            if (events == null || !condition.isValid(0))
            {
                return Result.UNKNOWN;
            }
            boolean matches = condition.kind == RoutineCondition.Kind.GAME_MESSAGE
                ? events.hasGameMessage(condition.message, condition.withinSeconds)
                : events.hasSound(condition.id, condition.withinSeconds);
            return matches ? Result.TRUE : Result.FALSE;
        }
        Integer actual = readValue(condition, client);
        if (actual == null || condition.comparison == null)
        {
            return Result.UNKNOWN;
        }
        return condition.comparison.matches(actual, condition.value) ? Result.TRUE : Result.FALSE;
    }

    private static Result evaluateGroup(RoutineCondition condition, Client client, ConditionEvents events,
        com.routineautopilot.playback.RoutineTimers timers)
    {
        if (condition.children == null || condition.children.isEmpty())
        {
            return Result.UNKNOWN;
        }
        if (condition.kind == RoutineCondition.Kind.NOT)
        {
            if (condition.children.size() != 1)
            {
                return Result.UNKNOWN;
            }
            Result result = evaluate(condition.children.get(0), client, events, timers);
            return result == Result.UNKNOWN ? result : result == Result.TRUE ? Result.FALSE : Result.TRUE;
        }
        boolean hasUnknown = false;
        for (RoutineCondition child : condition.children)
        {
            Result result = evaluate(child, client, events, timers);
            if (condition.kind == RoutineCondition.Kind.ALL && result == Result.FALSE)
            {
                return Result.FALSE;
            }
            if (condition.kind == RoutineCondition.Kind.ANY && result == Result.TRUE)
            {
                return Result.TRUE;
            }
            hasUnknown |= result == Result.UNKNOWN;
        }
        if (hasUnknown)
        {
            return Result.UNKNOWN;
        }
        return condition.kind == RoutineCondition.Kind.ALL ? Result.TRUE : Result.FALSE;
    }

    private static Integer readValue(RoutineCondition condition, Client client)
    {
        switch (condition.kind)
        {
            case WORLD:
                return client.getWorld() > 0 ? client.getWorld() : null;
            case INVENTORY_ITEM:
                return itemQuantity(client.getItemContainer(InventoryID.INV), condition.id);
            case INVENTORY_CLUE_SCROLL:
            case INVENTORY_HERB_SEED:
                return inventoryGroupQuantity(client, condition.kind);
            case EQUIPMENT_ITEM:
                return itemQuantity(client.getItemContainer(InventoryID.WORN), condition.id);
            case BANK_ITEM:
                return InterfaceClosures.isOpen(client, InterfaceID.BANKMAIN)
                    ? itemQuantity(client.getItemContainer(InventoryID.BANK), condition.id) : null;
            case LOCATION:
                WorldPoint position = playerLocation(client);
                if (position == null)
                {
                    return null;
                }
                return position.getPlane() == condition.plane
                    && position.distanceTo(new WorldPoint(condition.x, condition.y, condition.plane)) <= condition.radius ? 1 : 0;
            case NPC_NEAR:
                return nearbyNpcs(client, condition.id, condition.radius);
            case OBJECT_NEAR:
                return nearbyObjects(client, condition.id, condition.radius);
            case INTERFACE_OPEN:
                return condition.id < 0 ? null : InterfaceClosures.isOpen(client, condition.id) ? 1 : 0;
            case SLAYER_REMAINING:
                return client.getVarpValue(VarPlayerID.SLAYER_COUNT);
            case SKILL_LEVEL:
                try
                {
                    Skill skill = Skill.valueOf(condition.skill);
                    return condition.useBoostedLevel ? client.getBoostedSkillLevel(skill) : client.getRealSkillLevel(skill);
                }
                catch (IllegalArgumentException | NullPointerException exception)
                {
                    return null;
                }
            case VARBIT:
                return condition.id < 0 ? null : client.getVarbitValue(condition.id);
            case VARP:
                return condition.id < 0 ? null : client.getVarpValue(condition.id);
            default:
                return null;
        }
    }

    private static Integer inventoryGroupQuantity(Client client, RoutineCondition.Kind kind)
    {
        ItemContainer inventory = client.getItemContainer(InventoryID.INV);
        if (inventory == null)
        {
            return null;
        }
        int quantity = 0;
        for (Item item : inventory.getItems())
        {
            if (item == null || item.getId() < 0)
            {
                continue;
            }
            net.runelite.api.ItemComposition definition = client.getItemDefinition(item.getId());
            if (definition != null && definition.getNote() == -1
                && InventoryItemGroups.matches(kind, definition.getName()))
            {
                quantity += item.getQuantity();
            }
        }
        return quantity;
    }

    private static Integer itemQuantity(ItemContainer container, int itemId)
    {
        if (container == null || itemId < 0)
        {
            return null;
        }
        int quantity = 0;
        for (Item item : container.getItems())
        {
            if (item != null && item.getId() == itemId)
            {
                quantity += item.getQuantity();
            }
        }
        return quantity;
    }

    private static WorldPoint playerLocation(Client client)
    {
        return client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
    }

    private static Integer nearbyNpcs(Client client, int npcId, int radius)
    {
        WorldPoint player = playerLocation(client);
        if (player == null || client.getTopLevelWorldView() == null || npcId < 0)
        {
            return null;
        }
        int count = 0;
        for (NPC npc : client.getTopLevelWorldView().npcs())
        {
            WorldPoint location = npc.getWorldLocation();
            if (npc.getId() == npcId && location != null && location.getPlane() == player.getPlane()
                && location.distanceTo(player) <= radius)
            {
                count++;
            }
        }
        return count;
    }

    private static Integer nearbyObjects(Client client, int objectId, int conditionRadius)
    {
        WorldPoint player = playerLocation(client);
        net.runelite.api.WorldView worldView = client.getTopLevelWorldView();
        if (player == null || worldView == null || worldView.getScene() == null || objectId < 0)
        {
            return null;
        }
        Tile[][][] tiles = worldView.getScene().getTiles();
        if (tiles == null || player.getPlane() < 0 || player.getPlane() >= tiles.length)
        {
            return null;
        }
        net.runelite.api.coords.LocalPoint localPosition = client.getLocalPlayer().getLocalLocation();
        if (localPosition == null)
        {
            return null;
        }
        Tile[][] planeTiles = tiles[player.getPlane()];
        if (planeTiles == null)
        {
            return null;
        }
        int sceneX = localPosition.getSceneX();
        int sceneY = localPosition.getSceneY();
        int radius = Math.max(0, Math.min(32, conditionRadius));
        int count = 0;
        for (int x = Math.max(0, sceneX - radius); x < Math.min(planeTiles.length, sceneX + radius + 1); x++)
        {
            Tile[] column = planeTiles[x];
            if (column == null)
            {
                continue;
            }
            for (int y = Math.max(0, sceneY - radius); y < Math.min(column.length, sceneY + radius + 1); y++)
            {
                Tile tile = column[y];
                if (tile == null || tile.getWorldLocation() == null || tile.getWorldLocation().distanceTo(player) > radius)
                {
                    continue;
                }
                if (matchesObject(tile.getWallObject(), objectId) || matchesObject(tile.getDecorativeObject(), objectId)
                    || matchesObject(tile.getGroundObject(), objectId))
                {
                    count++;
                }
                if (tile.getGameObjects() != null)
                {
                    for (TileObject object : tile.getGameObjects())
                    {
                        if (matchesObject(object, objectId) && tile.getWorldLocation().equals(object.getWorldLocation()))
                        {
                            count++;
                        }
                    }
                }
            }
        }
        return count;
    }

    private static boolean matchesObject(TileObject object, int id)
    {
        return object != null && object.getId() == id;
    }
}
