package com.routineautopilot.playback;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import org.junit.Test;

import static org.junit.Assert.*;

public class TeleportConfirmationTest
{
    @Test
    public void shortTeleportRequiresAClientJumpAndTheRecordedLanding()
    {
        AtomicReference<WorldPoint> worldPosition = new AtomicReference<>(new WorldPoint(3200, 3200, 0));
        AtomicReference<LocalPoint> localPosition = new AtomicReference<>(new LocalPoint(1000, 1000, net.runelite.api.WorldView.TOPLEVEL));
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (proxy, method, arguments) ->
            {
                if (method.getName().equals("getWorldLocation")) return worldPosition.get();
                if (method.getName().equals("getLocalLocation")) return localPosition.get();
                return null;
            });
        net.runelite.api.WorldView worldView = (net.runelite.api.WorldView) Proxy.newProxyInstance(
            net.runelite.api.WorldView.class.getClassLoader(), new Class<?>[]{net.runelite.api.WorldView.class},
            (proxy, method, arguments) -> 0);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getLocalPlayer": return player;
                    case "getGameState": return GameState.LOGGED_IN;
                    case "getTopLevelWorldView": return worldView;
                    default: return null;
                }
            });
        RoutineStep teleport = new RoutineStep();
        teleport.type = StepType.WIDGET;
        teleport.option = "Cast";
        teleport.target = "Teleport";
        teleport.resultLocation = new RoutePoint(new WorldPoint(3202, 3200, 0));
        ActionConfirmation confirmation = new ActionConfirmation();
        confirmation.start(teleport, client, null);
        worldPosition.set(new WorldPoint(3201, 3200, 0));
        localPosition.set(new LocalPoint(1008, 1000, net.runelite.api.WorldView.TOPLEVEL));
        confirmation.observeClientTeleportMovement();
        assertFalse(confirmation.confirmsMovement(worldPosition.get()));

        worldPosition.set(new WorldPoint(3202, 3200, 0));
        localPosition.set(new LocalPoint(1264, 1000, net.runelite.api.WorldView.TOPLEVEL));
        confirmation.observeClientTeleportMovement();
        assertTrue(confirmation.confirmsMovement(worldPosition.get()));
    }

    @Test
    public void repeatedTeleportClicksDoNotResetTheOriginOrRequireANearbyFollowingRoute()
    {
        AtomicReference<WorldPoint> position = new AtomicReference<>(new WorldPoint(3200, 3200, 0));
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (proxy, method, arguments) -> method.getName().equals("getWorldLocation") ? position.get() : null);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) -> method.getName().equals("getLocalPlayer") ? player : null);
        MenuEntry entry = (MenuEntry) Proxy.newProxyInstance(MenuEntry.class.getClassLoader(), new Class<?>[]{MenuEntry.class},
            (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getType": return MenuAction.CC_OP;
                    case "getOption": return "Cast";
                    case "getTarget": return "Falador Teleport";
                    case "getIdentifier": return 42;
                    case "getParam0": case "getParam1": case "getItemId": case "getItemOp": return 0;
                    default: return null;
                }
            });
        RoutineStep teleport = new RoutineStep();
        teleport.type = StepType.WIDGET;
        teleport.option = "Cast";
        teleport.target = "Falador Teleport";
        teleport.menuAction = "CC_OP";
        teleport.targetId = 42;
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(2800, 3400, 0));
        Routine routine = new Routine();
        routine.steps.add(teleport);
        routine.steps.add(walk);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);
        guide.onClick(client, new MenuOptionClicked(entry));
        assertTrue(guide.isWaitingForAction());

        position.set(new WorldPoint(2965, 3339, 0));
        guide.onClick(client, new MenuOptionClicked(entry));
        guide.onPosition(position.get());

        assertSame(walk, guide.getCurrentStep());
    }

    @Test
    public void teleportWaitsForMovementToTheRecordedDestination()
    {
        WorldPoint origin = new WorldPoint(3200, 3200, 0);
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
            new Class<?>[]{Player.class}, (proxy, method, arguments) ->
                method.getName().equals("getWorldLocation") ? origin : null);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) ->
                method.getName().equals("getLocalPlayer") ? player : null);
        RoutineStep teleport = new RoutineStep();
        teleport.type = StepType.WIDGET;
        teleport.option = "Cast";
        teleport.target = "Camelot Teleport";
        teleport.resultLocation = new RoutePoint(new WorldPoint(2757, 3477, 0));
        ActionConfirmation confirmation = new ActionConfirmation();
        confirmation.start(teleport, client, null);

        assertFalse(confirmation.confirmsMovement(origin));
        assertFalse(confirmation.confirmsMovement(new WorldPoint(3100, 3200, 0)));
        assertTrue(confirmation.confirmsMovement(new WorldPoint(2757, 3477, 0)));
        assertFalse(confirmation.confirmsInventory(null));
    }

    @Test
    public void teleportAcceptsLandingsWithinTwentyTilesOnTheRecordedPlane()
    {
        WorldPoint origin = new WorldPoint(3200, 3200, 0);
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
            new Class<?>[]{Player.class}, (proxy, method, arguments) ->
                method.getName().equals("getWorldLocation") ? origin : null);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) ->
                method.getName().equals("getLocalPlayer") ? player : null);
        RoutineStep teleport = new RoutineStep();
        teleport.type = StepType.WIDGET;
        teleport.option = "Cast";
        teleport.target = "Falador Teleport";
        teleport.resultLocation = new RoutePoint(new WorldPoint(2965, 3339, 0));
        ActionConfirmation confirmation = new ActionConfirmation();

        confirmation.start(teleport, client, null);
        assertTrue(confirmation.confirmsMovement(new WorldPoint(2985, 3339, 0)));

        confirmation.start(teleport, client, null);
        assertFalse(confirmation.confirmsMovement(new WorldPoint(2986, 3339, 0)));

        confirmation.start(teleport, client, null);
        assertFalse(confirmation.confirmsMovement(new WorldPoint(2965, 3339, 1)));
    }
}
