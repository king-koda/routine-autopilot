package com.routineautopilot.playback;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.lang.reflect.Proxy;
import net.runelite.api.Client;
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
