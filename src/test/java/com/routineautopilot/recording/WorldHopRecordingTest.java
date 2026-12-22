package com.routineautopilot.recording;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.StepType;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import org.junit.Test;
import static org.junit.Assert.*;

public class WorldHopRecordingTest
{
    @Test
    public void recordsTheDestinationOnceAndIgnoresHopsWhilePaused()
    {
        AtomicInteger world = new AtomicInteger(301);
        AtomicReference<GameState> state = new AtomicReference<>(GameState.LOGGED_IN);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) ->
            {
                if (method.getName().equals("getWorld")) return world.get();
                if (method.getName().equals("getGameState")) return state.get();
                return null;
            });
        RoutineRecorder recorder = new RoutineRecorder();
        recorder.start(client);
        state.set(GameState.HOPPING);
        world.set(302);
        recorder.observeWorld(client);
        state.set(GameState.LOGGED_IN);
        recorder.observeWorld(client);
        recorder.observeWorld(client);
        recorder.pause();
        world.set(303);
        recorder.observeWorld(client);
        recorder.resume();
        recorder.observeWorld(client);

        Routine result = recorder.stop();
        assertEquals(1, result.steps.size());
        assertEquals(StepType.WORLD_HOP, result.steps.get(0).type);
        assertEquals(302, result.steps.get(0).targetWorld);
    }
}
