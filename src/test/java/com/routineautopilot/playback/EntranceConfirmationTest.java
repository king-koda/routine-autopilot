package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.lang.reflect.Proxy;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.*;

public class EntranceConfirmationTest
{
    @Test
    public void confirmsAnInstanceEntranceAfterLoadingEvenWhenCoordinatesAreReused()
    {
        WorldPoint location = new WorldPoint(3200, 3200, 0);
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (proxy, method, arguments) -> method.getName().equals("getWorldLocation") ? location : null);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) ->
            {
                if (method.getName().equals("getLocalPlayer")) return player;
                if (method.getName().equals("getGameState")) return GameState.LOGGED_IN;
                return null;
            });
        RoutineStep entrance = new RoutineStep();
        entrance.type = StepType.OBJECT;
        entrance.option = "Enter";
        entrance.location = new RoutePoint(location);
        ActionConfirmation confirmation = new ActionConfirmation();
        confirmation.start(entrance, client, null);

        assertFalse(confirmation.confirmsMovement(location));
        confirmation.observeSceneState(GameState.LOADING);
        assertFalse(confirmation.confirmsMovement(location));
        confirmation.observeSceneState(GameState.LOGGED_IN);
        assertTrue(confirmation.confirmsMovement(location));
    }
}
