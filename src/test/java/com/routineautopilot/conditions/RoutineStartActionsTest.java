package com.routineautopilot.conditions;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.lang.reflect.Proxy;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuOptionClicked;
import org.junit.Test;

import static org.junit.Assert.*;

public class RoutineStartActionsTest
{
    @Test
    public void matchesOnlyTheRecordedTeleportActionAndTarget()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.option = "Cast";
        step.target = "Falador Teleport";
        step.menuAction = "CC_OP";
        step.targetId = 42;
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) -> null);

        assertTrue(RoutineStartActions.matches(step, client, click("Falador Teleport", 42)));
        assertFalse(RoutineStartActions.matches(step, client, click("Camelot Teleport", 42)));
        assertFalse(RoutineStartActions.matches(step, client, click("Falador Teleport", 43)));
    }

    private MenuOptionClicked click(String target, int id)
    {
        MenuEntry entry = (MenuEntry) Proxy.newProxyInstance(MenuEntry.class.getClassLoader(),
            new Class<?>[]{MenuEntry.class}, (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getType": return MenuAction.CC_OP;
                    case "getOption": return "Cast";
                    case "getTarget": return target;
                    case "getIdentifier": return id;
                    case "getParam0": case "getParam1": case "getItemId": case "getItemOp": return 0;
                    default: return null;
                }
            });
        return new MenuOptionClicked(entry);
    }
}
