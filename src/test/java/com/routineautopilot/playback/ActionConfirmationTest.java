package com.routineautopilot.playback;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.StepType;

import java.lang.reflect.Proxy;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.TileObject;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.widgets.Widget;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.ActorDeath;
import org.junit.Test;

import static org.junit.Assert.*;

public class ActionConfirmationTest
{
    @Test
    public void selectingATargetedSpellDoesNotConfirmItsEffect()
    {
        Widget selectedSpell = (Widget) Proxy.newProxyInstance(Widget.class.getClassLoader(),
            new Class<?>[]{Widget.class}, (proxy, method, arguments) -> method.getName().equals("getId") ? 123 : null);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) ->
                method.getName().equals("getSelectedWidget") ? selectedSpell : null);
        RoutineStep spell = new RoutineStep();
        spell.type = StepType.WIDGET;
        spell.option = "Cast";
        spell.target = "Low Alchemy";
        spell.spellWidgetId = 123;
        ActionConfirmation confirmation = new ActionConfirmation();
        confirmation.start(spell, client, null);

        assertFalse(confirmation.confirmsSelection(client));
    }

    @Test
    public void objectDespawnDuringSceneLoadingDoesNotConfirmAnInteraction()
    {
        WorldPoint location = new WorldPoint(3200, 3200, 0);
        TileObject object = (TileObject) Proxy.newProxyInstance(TileObject.class.getClassLoader(),
            new Class<?>[]{TileObject.class}, (proxy, method, arguments) ->
            {
                if (method.getName().equals("getId")) return 123;
                if (method.getName().equals("getWorldLocation")) return location;
                return null;
            });
        java.util.concurrent.atomic.AtomicReference<GameState> gameState =
            new java.util.concurrent.atomic.AtomicReference<>(GameState.LOADING);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) ->
                method.getName().equals("getGameState") ? gameState.get() : null);
        RoutineStep step = new RoutineStep();
        step.type = StepType.OBJECT;
        step.option = "Chop down";
        step.targetId = 123;
        step.location = new RoutePoint(location);
        ActionConfirmation confirmation = new ActionConfirmation();
        confirmation.start(step, client, null);

        assertFalse(confirmation.confirmsObjectChange(object));
        gameState.set(GameState.LOGGED_IN);
        assertTrue(confirmation.confirmsObjectChange(object));
    }

    @Test
    public void killWaitsForTheTargetToDieAfterMyHit()
    {
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) -> null);
        NPC target = npcWithIndex(7);
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Attack";
        step.waitForNpcDeath = true;
        ActionConfirmation confirmation = new ActionConfirmation();
        confirmation.start(step, client, target);

        assertFalse(confirmation.confirmsNpcDeath(new ActorDeath(target)));
        HitsplatApplied hit = new HitsplatApplied();
        hit.setActor(target);
        hit.setHitsplat(hitsplat(HitsplatID.DAMAGE_ME, 5));
        assertFalse(confirmation.confirmsHit(hit));
        assertFalse(confirmation.confirmsNpcDeath(new ActorDeath(npcWithIndex(8))));
        assertTrue(confirmation.confirmsNpcDeath(new ActorDeath(target)));
    }

    @Test
    public void attackRequiresMyDamageOnTheTargetNpc()
    {
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) -> null);
        NPC target = npcWithIndex(7);
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Attack";
        ActionConfirmation confirmation = new ActionConfirmation();
        confirmation.start(step, client, target);

        HitsplatApplied hit = new HitsplatApplied();
        hit.setActor(npcWithIndex(8));
        hit.setHitsplat(hitsplat(HitsplatID.DAMAGE_ME, 5));
        assertFalse(confirmation.confirmsHit(hit));

        hit.setActor(target);
        hit.setHitsplat(hitsplat(HitsplatID.DAMAGE_OTHER, 5));
        assertFalse(confirmation.confirmsHit(hit));

        hit.setHitsplat(hitsplat(HitsplatID.BLOCK_ME, 0));
        assertFalse(confirmation.confirmsHit(hit));

        hit.setHitsplat(hitsplat(HitsplatID.DAMAGE_ME, 5));
        assertTrue(confirmation.confirmsHit(hit));
    }

    private Hitsplat hitsplat(int type, int amount)
    {
        return new Hitsplat()
        {
            public int getHitsplatType() { return type; }
            public int getAmount() { return amount; }
            public int getDisappearsOnGameCycle() { return 0; }
        };
    }

    private NPC npcWithIndex(int index)
    {
        return (NPC) Proxy.newProxyInstance(NPC.class.getClassLoader(), new Class<?>[]{NPC.class},
            (proxy, method, arguments) -> method.getName().equals("getIndex") ? index : null);
    }
}
