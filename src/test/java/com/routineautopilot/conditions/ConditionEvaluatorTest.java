package com.routineautopilot.conditions;

import com.routineautopilot.model.RoutineCondition;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.widgets.Widget;
import org.junit.Test;
import static com.routineautopilot.conditions.ConditionEvaluator.Result.*;
import static org.junit.Assert.*;

public class ConditionEvaluatorTest
{
    @Test
    public void countsMatchingItemsAcrossSlots()
    {
        ItemContainer inventory = container(new Item(10, 2), null, new Item(11, 8), new Item(10, 3));
        Client client = client((proxy, method, arguments) -> {
            if (method.getName().equals("getItemContainer"))
            {
                return Integer.valueOf(InventoryID.INV).equals(arguments[0]) ? inventory : null;
            }
            return null;
        });
        RoutineCondition condition = condition(RoutineCondition.Kind.INVENTORY_ITEM, 10, 5);

        assertEquals(TRUE, ConditionEvaluator.evaluate(condition, client));
        condition.value = 6;
        assertEquals(FALSE, ConditionEvaluator.evaluate(condition, client));
        condition.kind = RoutineCondition.Kind.EQUIPMENT_ITEM;
        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(condition, client));
    }

    @Test
    public void closedBankIsUnknownRatherThanEmpty()
    {
        Client client = client((proxy, method, arguments) -> null);
        RoutineCondition condition = condition(RoutineCondition.Kind.BANK_ITEM, 10, 0);
        condition.comparison = RoutineCondition.Comparison.EQUAL;

        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(condition, client));
    }

    @Test
    public void locationChecksRespectPlaneAndRadius()
    {
        Player player = proxy(Player.class, (proxy, method, arguments) ->
            method.getName().equals("getWorldLocation") ? new WorldPoint(3200, 3200, 0) : null);
        Client client = client((proxy, method, arguments) ->
            method.getName().equals("getLocalPlayer") ? player : null);
        RoutineCondition condition = condition(RoutineCondition.Kind.LOCATION, -1, 1);
        condition.x = 3205;
        condition.y = 3205;
        condition.radius = 5;

        assertEquals(TRUE, ConditionEvaluator.evaluate(condition, client));
        condition.plane = 1;
        assertEquals(FALSE, ConditionEvaluator.evaluate(condition, client));
        condition.plane = 0;
        condition.radius = 4;
        assertEquals(FALSE, ConditionEvaluator.evaluate(condition, client));
    }

    @Test
    public void interfaceVisibilityAndSkillBoostsAreObserved()
    {
        Widget widget = proxy(Widget.class, (proxy, method, arguments) ->
            method.getName().equals("isHidden") ? false : null);
        Client client = client((proxy, method, arguments) -> {
            switch (method.getName())
            {
                case "getWidget": return widget;
                case "getRealSkillLevel": return 50;
                case "getBoostedSkillLevel": return 55;
                default: return null;
            }
        });
        RoutineCondition condition = condition(RoutineCondition.Kind.INTERFACE_OPEN, 123, 1);
        assertEquals(TRUE, ConditionEvaluator.evaluate(condition, client));

        condition.kind = RoutineCondition.Kind.SKILL_LEVEL;
        condition.skill = Skill.ATTACK.name();
        condition.value = 55;
        assertEquals(FALSE, ConditionEvaluator.evaluate(condition, client));
        condition.useBoostedLevel = true;
        assertEquals(TRUE, ConditionEvaluator.evaluate(condition, client));
        condition.skill = "INVALID";
        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(condition, client));
    }

    @Test
    public void groupsPreserveUnknownUnlessAnotherChildDeterminesTheResult()
    {
        Client client = client((proxy, method, arguments) ->
            method.getName().equals("getVarpValue") ? 3 : null);
        RoutineCondition group = new RoutineCondition();
        group.children.add(condition(RoutineCondition.Kind.VARP, 1, 3));
        group.children.add(condition(RoutineCondition.Kind.BANK_ITEM, 10, 1));

        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(group, client));
        group.kind = RoutineCondition.Kind.ANY;
        assertEquals(TRUE, ConditionEvaluator.evaluate(group, client));
        group.kind = RoutineCondition.Kind.ALL;
        group.children.get(0).value = 4;
        assertEquals(FALSE, ConditionEvaluator.evaluate(group, client));
        group.kind = RoutineCondition.Kind.NOT;
        group.children.remove(0);
        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(group, client));
    }

    @Test
    public void loggedOutAndInvalidConditionsRemainUnknown()
    {
        Client loggedOut = proxy(Client.class, (proxy, method, arguments) ->
            method.getName().equals("getGameState") ? GameState.LOGIN_SCREEN : null);
        RoutineCondition condition = condition(RoutineCondition.Kind.VARP, 1, 1);

        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(condition, loggedOut));
        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(null, loggedOut));
        assertEquals(UNKNOWN, ConditionEvaluator.evaluate(condition, null));
    }

    private RoutineCondition condition(RoutineCondition.Kind kind, int id, int value)
    {
        RoutineCondition condition = new RoutineCondition();
        condition.kind = kind;
        condition.id = id;
        condition.value = value;
        return condition;
    }

    private ItemContainer container(Item... items)
    {
        return proxy(ItemContainer.class, (proxy, method, arguments) ->
            method.getName().equals("getItems") ? items : null);
    }

    private Client client(InvocationHandler responses)
    {
        return proxy(Client.class, (proxy, method, arguments) ->
            method.getName().equals("getGameState") ? GameState.LOGGED_IN
                : responses.invoke(proxy, method, arguments));
    }

    private <T> T proxy(Class<T> type, InvocationHandler responses)
    {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, responses));
    }
}
