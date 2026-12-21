package com.routineautopilot.playback;

import com.routineautopilot.interaction.KillTargetMatcher;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.runelite.api.Actor;
import net.runelite.api.NPC;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.HitsplatApplied;

class NpcKillCounter
{
    private final Set<Actor> hitTargets = Collections.newSetFromMap(new IdentityHashMap<>());
    private int kills;

    void onHit(RoutineStep step, HitsplatApplied event)
    {
        if (step == null || step.type != StepType.KILL_NPCS || step.useSlayerRemaining || !(event.getActor() instanceof NPC)
            || !KillTargetMatcher.matches(step, ((NPC) event.getActor()).getId(), ((NPC) event.getActor()).getName())
            || event.getHitsplat() == null
            || !event.getHitsplat().isMine() || event.getHitsplat().getAmount() <= 0)
        {
            return;
        }
        hitTargets.add(event.getActor());
    }

    boolean onDeath(RoutineStep step, ActorDeath event)
    {
        if (step == null || step.type != StepType.KILL_NPCS || !hitTargets.remove(event.getActor()))
        {
            return false;
        }
        kills++;
        return kills >= Math.max(1, step.requiredKills);
    }

    int getKills()
    {
        return kills;
    }

    void reset()
    {
        hitTargets.clear();
        kills = 0;
    }
}
