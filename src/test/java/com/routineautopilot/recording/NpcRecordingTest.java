package com.routineautopilot.recording;

import com.routineautopilot.model.Routine;

import java.lang.reflect.Proxy;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;

import static org.junit.Assert.*;

public class NpcRecordingTest
{
    @Test
    public void doesNotSaveATradeClickUntilTheShopOpens()
    {
        RoutineRecorder recorder = new RoutineRecorder();
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) -> null);
        NPC npc = (NPC) Proxy.newProxyInstance(NPC.class.getClassLoader(), new Class<?>[]{NPC.class},
            (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getId": return 123;
                    case "getIndex": return 7;
                    case "getWorldLocation": return new WorldPoint(3200, 3200, 0);
                    default: return null;
                }
            });
        MenuEntry entry = (MenuEntry) Proxy.newProxyInstance(MenuEntry.class.getClassLoader(),
            new Class<?>[]{MenuEntry.class}, (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getType": return MenuAction.NPC_FIRST_OPTION;
                    case "getOption": return "Trade";
                    case "getTarget": return "Shop keeper";
                    case "getIdentifier": return 7;
                    case "getParam0":
                    case "getParam1": return 0;
                    case "getNpc": return npc;
                    default: return null;
                }
            });
        recorder.start(client);
        recorder.recordClick(client, new MenuOptionClicked(entry));
        WidgetLoaded shop = new WidgetLoaded();
        shop.setGroupId(InterfaceID.SHOPMAIN);
        recorder.recordInterfaceOpened(shop);

        Routine routine = recorder.stop();
        assertEquals(1, routine.steps.size());
        assertEquals("Trade", routine.steps.get(0).option);
        assertEquals(InterfaceID.SHOPMAIN, routine.steps.get(0).resultWidgetGroup);

        recorder.start(client);
        recorder.recordClick(client, new MenuOptionClicked(entry));
        assertTrue(recorder.stop().steps.isEmpty());
    }
}
