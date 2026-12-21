package com.routineautopilot.playback;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.lang.reflect.Proxy;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.HitsplatApplied;
import org.junit.Test;

import static org.junit.Assert.*;

public class NpcKillCounterTest
{
    @Test
    public void countsOnlyMatchingNpcsHitByThePlayerOnce()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.KILL_NPCS;
        step.targetId = 123;
        step.requiredKills = 2;
        NpcKillCounter counter = new NpcKillCounter();
        NPC first = npc(123);
        NPC second = npc(123);
        NPC other = npc(456);

        counter.onHit(step, hit(other));
        assertFalse(counter.onDeath(step, new ActorDeath(other)));
        counter.onHit(step, hit(first));
        assertFalse(counter.onDeath(step, new ActorDeath(first)));
        assertFalse(counter.onDeath(step, new ActorDeath(first)));
        assertEquals(1, counter.getKills());
        counter.onHit(step, hit(second));
        assertTrue(counter.onDeath(step, new ActorDeath(second)));
    }

    private NPC npc(int id)
    {
        return (NPC) Proxy.newProxyInstance(NPC.class.getClassLoader(), new Class<?>[]{NPC.class},
            (proxy, method, arguments) -> method.getName().equals("getId") ? id : null);
    }

    private HitsplatApplied hit(NPC npc)
    {
        HitsplatApplied event = new HitsplatApplied();
        event.setActor(npc);
        event.setHitsplat(new Hitsplat()
        {
            public int getHitsplatType() { return HitsplatID.DAMAGE_ME; }
            public int getAmount() { return 1; }
            public int getDisappearsOnGameCycle() { return 0; }
        });
        return event;
    }
}
