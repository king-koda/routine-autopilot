package com.routineautopilot.routing;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.playback.RoutineGuide;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class RouteResynchronizerTest
{
    @Test
    public void neverSkipsAnInteractionToReachALaterNearbyObject()
    {
        Routine routine = new Routine();
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(3000, 3000, 0));
        RoutineStep npc = new RoutineStep();
        npc.type = StepType.NPC;
        npc.location = new RoutePoint(new WorldPoint(3050, 3000, 0));
        RoutineStep object = new RoutineStep();
        object.type = StepType.OBJECT;
        object.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        java.util.Collections.addAll(routine.steps, walk, npc, object);

        assertEquals(0, RouteResynchronizer.findNearbyStep(routine, 0, new WorldPoint(3200, 3200, 0)));
        assertEquals(1, RouteResynchronizer.findNearbyStep(routine, 0, new WorldPoint(3050, 3000, 0)));
    }

    @Test
    public void neverSkipsAnIfOrConditionalWalk()
    {
        Routine routine = new Routine();
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(3000, 3000, 0));
        RoutineStep condition = new RoutineStep();
        condition.type = StepType.IF_CONDITION;
        RoutineStep object = new RoutineStep();
        object.type = StepType.OBJECT;
        object.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        java.util.Collections.addAll(routine.steps, walk, condition, object);
        WorldPoint destination = new WorldPoint(3200, 3200, 0);
        assertEquals(0, RouteResynchronizer.findNearbyStep(routine, 0, destination));
        walk.condition = new com.routineautopilot.model.RoutineCondition();
        routine.steps.remove(condition);
        assertEquals(0, RouteResynchronizer.findNearbyStep(routine, 0, destination));
    }

    @Test
    public void findsTheRouteWithoutCompletingItsDestination()
    {
        Routine routine = new Routine();
        RoutineStep teleport = new RoutineStep();
        teleport.type = StepType.WIDGET;
        teleport.option = "Cast";
        teleport.target = "Camelot Teleport";
        routine.steps.add(teleport);
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(2786, 3478, 0));
        routine.steps.add(walk);
        RoutineStep npc = new RoutineStep();
        npc.type = StepType.NPC;
        npc.location = new RoutePoint(new WorldPoint(2815, 3466, 0));
        routine.steps.add(npc);

        assertEquals(0, RouteResynchronizer.findNearbyStep(routine, 0, new WorldPoint(2780, 3478, 0)));
        assertEquals(1, RouteResynchronizer.findNearbyStep(routine, 1, new WorldPoint(2780, 3478, 0)));
    }

    @Test
    public void doesNotSelectAnInteractionOnAnotherPlane()
    {
        Routine routine = new Routine();
        RoutineStep npc = new RoutineStep();
        npc.type = StepType.NPC;
        npc.location = new RoutePoint(new WorldPoint(3200, 3200, 1));
        routine.steps.add(npc);

        assertEquals(0, RouteResynchronizer.findNearbyStep(routine, 0, new WorldPoint(3200, 3200, 0)));
    }

    @Test
    public void nearbyNpcStillRequiresItsAction()
    {
        Routine routine = new Routine();
        RoutineStep npc = new RoutineStep();
        npc.type = StepType.NPC;
        npc.location = new RoutePoint(new WorldPoint(2815, 3466, 0));
        routine.steps.add(npc);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        guide.onPosition(new WorldPoint(2814, 3466, 0));

        assertSame(npc, guide.getCurrentStep());
        assertFalse(guide.isWaitingForAction());
    }
}
