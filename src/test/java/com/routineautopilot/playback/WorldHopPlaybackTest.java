package com.routineautopilot.playback;

import com.routineautopilot.conditions.ConditionEvaluator;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import org.junit.Test;
import static org.junit.Assert.*;

public class WorldHopPlaybackTest
{
    @Test
    public void advancesOnlyAfterTheRequestedWorldIsLoggedIn()
    {
        AtomicInteger world = new AtomicInteger(301);
        AtomicReference<GameState> state = new AtomicReference<>(GameState.LOGGED_IN);
        Client client = client(world, state);
        RoutineStep hop = new RoutineStep();
        hop.type = StepType.WORLD_HOP;
        hop.targetWorld = 304;
        RoutineStep after = new RoutineStep();
        after.type = StepType.WALK;
        Routine routine = new Routine();
        routine.steps.add(hop);
        routine.steps.add(after);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        assertTrue(guide.prepareCurrentStep(client));
        assertSame(hop, guide.getCurrentStep());
        state.set(GameState.HOPPING);
        world.set(304);
        assertTrue(guide.prepareCurrentStep(client));
        assertSame(hop, guide.getCurrentStep());
        world.set(302);
        state.set(GameState.LOGGED_IN);
        assertTrue(guide.prepareCurrentStep(client));
        assertSame(hop, guide.getCurrentStep());
        world.set(304);
        assertTrue(guide.prepareCurrentStep(client));
        assertSame(after, guide.getCurrentStep());
    }

    @Test
    public void worldConditionIsUnknownWhileHopping()
    {
        AtomicInteger world = new AtomicInteger(301);
        AtomicReference<GameState> state = new AtomicReference<>(GameState.LOGGED_IN);
        RoutineCondition condition = new RoutineCondition();
        condition.kind = RoutineCondition.Kind.WORLD;
        condition.comparison = RoutineCondition.Comparison.EQUAL;
        condition.value = 301;
        Client client = client(world, state);

        assertEquals(ConditionEvaluator.Result.TRUE, ConditionEvaluator.evaluate(condition, client));
        world.set(302);
        assertEquals(ConditionEvaluator.Result.FALSE, ConditionEvaluator.evaluate(condition, client));
        state.set(GameState.HOPPING);
        assertEquals(ConditionEvaluator.Result.UNKNOWN, ConditionEvaluator.evaluate(condition, client));
    }

    private Client client(AtomicInteger world, AtomicReference<GameState> state)
    {
        return (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) ->
            {
                if (method.getName().equals("getWorld")) return world.get();
                if (method.getName().equals("getGameState")) return state.get();
                return null;
            });
    }
}
