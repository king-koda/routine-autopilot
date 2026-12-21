package com.routineautopilot.interaction;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class TeleportDiscontinuityTest
{
    @Test
    public void gradualWalkingDoesNotCountAsATeleport()
    {
        AtomicReference<LocalPoint> position = new AtomicReference<>(new LocalPoint(1000, 1000, net.runelite.api.WorldView.TOPLEVEL));
        Client client = clientAt(position);
        TeleportDiscontinuity movement = new TeleportDiscontinuity();
        assertFalse(movement.observe(client));
        for (int x = 1008; x <= 1256; x += 8)
        {
            position.set(new LocalPoint(x, 1000, net.runelite.api.WorldView.TOPLEVEL));
            assertFalse(movement.observe(client));
        }
    }

    @Test
    public void aTwoTileJumpIsDetected()
    {
        AtomicReference<LocalPoint> position = new AtomicReference<>(new LocalPoint(1000, 1000, net.runelite.api.WorldView.TOPLEVEL));
        Client client = clientAt(position);
        TeleportDiscontinuity movement = new TeleportDiscontinuity();
        assertFalse(movement.observe(client));
        position.set(new LocalPoint(1256, 1000, net.runelite.api.WorldView.TOPLEVEL));
        assertTrue(movement.observe(client));
        assertFalse(movement.observe(client));
    }

    @Test
    public void resettingDoesNotTurnASceneChangeIntoAJump()
    {
        AtomicReference<LocalPoint> position = new AtomicReference<>(new LocalPoint(1000, 1000, net.runelite.api.WorldView.TOPLEVEL));
        Client client = clientAt(position);
        TeleportDiscontinuity movement = new TeleportDiscontinuity();
        movement.observe(client);
        movement.reset();
        position.set(new LocalPoint(2000, 2000, net.runelite.api.WorldView.TOPLEVEL));
        assertFalse(movement.observe(client));
    }

    private Client clientAt(AtomicReference<LocalPoint> position)
    {
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
            new Class<?>[]{Player.class}, (proxy, method, arguments) ->
                method.getName().equals("getLocalLocation") ? position.get() : null);
        net.runelite.api.WorldView worldView = (net.runelite.api.WorldView) Proxy.newProxyInstance(
            net.runelite.api.WorldView.class.getClassLoader(), new Class<?>[]{net.runelite.api.WorldView.class},
            (proxy, method, arguments) -> 0);
        return (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getGameState": return GameState.LOGGED_IN;
                    case "getLocalPlayer": return player;
                    case "getTopLevelWorldView": return worldView;
                    default: return null;
                }
            });
    }
}
