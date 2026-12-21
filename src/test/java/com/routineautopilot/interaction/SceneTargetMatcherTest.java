package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class SceneTargetMatcherTest
{
    @Test
    public void requiresTheRecordedLadderAndTile()
    {
        RoutineStep ladder = new RoutineStep();
        ladder.type = StepType.OBJECT;
        ladder.targetId = 123;
        ladder.location = new RoutePoint(new WorldPoint(3200, 3200, 0));

        assertTrue(SceneTargetMatcher.matchesObject(ladder, 123, new RoutePoint(new WorldPoint(3200, 3200, 0))));
        assertFalse(SceneTargetMatcher.matchesObject(ladder, 123, new RoutePoint(new WorldPoint(3201, 3200, 0))));
        assertFalse(SceneTargetMatcher.matchesObject(ladder, 124, ladder.location));
        assertFalse(SceneTargetMatcher.matchesObject(ladder, 123, new RoutePoint(new WorldPoint(3200, 3200, 1))));
    }

    @Test
    public void permitsTheRecordedNpcToMoveBeyondTheRecordedArea()
    {
        RoutineStep npc = new RoutineStep();
        npc.type = StepType.NPC;
        npc.targetId = 456;
        npc.location = new RoutePoint(new WorldPoint(3200, 3200, 0));

        assertTrue(SceneTargetMatcher.matchesNpc(npc, 456, new WorldPoint(3203, 3202, 0)));
        assertTrue(SceneTargetMatcher.matchesNpc(npc, 456, new WorldPoint(3250, 3200, 0)));
        assertFalse(SceneTargetMatcher.matchesNpc(npc, 457, new WorldPoint(3200, 3200, 0)));
        assertFalse(SceneTargetMatcher.matchesNpc(npc, 456, new WorldPoint(3200, 3200, 1)));
    }

    @Test
    public void ladderRequiresTheCorrectFloorAndDestination()
    {
        RoutineStep ladder = new RoutineStep();
        ladder.type = StepType.OBJECT;
        ladder.option = "Climb-up";
        ladder.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        ladder.resultLocation = new RoutePoint(new WorldPoint(3201, 3200, 1));
        WorldPoint origin = new WorldPoint(3200, 3200, 0);

        assertFalse(MovementActions.reachedObjectDestination(ladder, origin, origin));
        assertFalse(MovementActions.reachedObjectDestination(ladder, origin, new WorldPoint(3250, 3200, 1)));
        assertTrue(MovementActions.reachedObjectDestination(ladder, origin, new WorldPoint(3201, 3200, 1)));
    }
}
