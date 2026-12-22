package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;

import static org.junit.Assert.*;

public class ItemInteractionOutcomesTest
{
    @Test
    public void withdrawRequiresTheCorrectItemAndQuantity()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.widgetId = InterfaceID.BANKMAIN << 16;
        step.widgetItemId = 123;
        step.option = "Withdraw-5";
        Map<Integer, Integer> before = new HashMap<>();
        Map<Integer, Integer> after = new HashMap<>();

        after.put(456, 5);
        assertFalse(ItemInteractionOutcomes.confirmsBankTransfer(step, before, after));
        after.put(123, 4);
        assertFalse(ItemInteractionOutcomes.confirmsBankTransfer(step, before, after));
        after.put(123, 5);
        assertTrue(ItemInteractionOutcomes.confirmsBankTransfer(step, before, after));
    }

    @Test
    public void depositRequiresTheItemToLeaveTheInventory()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.widgetId = InterfaceID.BANKSIDE << 16;
        step.widgetItemId = 123;
        step.option = "Deposit-1";
        Map<Integer, Integer> before = new HashMap<>();
        Map<Integer, Integer> after = new HashMap<>();
        before.put(123, 3);
        after.put(123, 2);
        assertTrue(ItemInteractionOutcomes.confirmsBankTransfer(step, before, after));
        after.put(123, 3);
        assertFalse(ItemInteractionOutcomes.confirmsBankTransfer(step, before, after));
    }

    @Test
    public void onlyTakeIsTreatedAsGroundPickup()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.GROUND_ITEM;
        step.option = "Take";
        assertTrue(ItemInteractionOutcomes.isGroundPickup(step));
        step.option = "Use";
        assertFalse(ItemInteractionOutcomes.isGroundPickup(step));
    }

    @Test
    public void groundPickupMatchesTheItemRegardlessOfItsTileOrMenuPosition()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.GROUND_ITEM;
        step.option = "Take";
        step.targetId = 123;

        assertTrue(ItemInteractionOutcomes.matchesGroundPickup(step, 123, "Take"));
        assertFalse(ItemInteractionOutcomes.matchesGroundPickup(step, 456, "Take"));
        assertFalse(ItemInteractionOutcomes.matchesGroundPickup(step, 123, "Use"));
    }

    @Test
    public void onlyPickupsFollowingCombatUseDropPrioritisation()
    {
        RoutineStep kill = new RoutineStep();
        kill.type = StepType.KILL_NPCS;
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        RoutineStep pickup = new RoutineStep();
        pickup.type = StepType.GROUND_ITEM;
        pickup.option = "Take";
        RoutineStep gathering = new RoutineStep();
        gathering.type = StepType.OBJECT;

        assertTrue(ItemInteractionOutcomes.isPickupAfterCombat(java.util.List.of(kill, walk, pickup), 2));
        assertFalse(ItemInteractionOutcomes.isPickupAfterCombat(java.util.List.of(kill, gathering, pickup), 2));
        assertFalse(ItemInteractionOutcomes.isPickupAfterCombat(java.util.List.of(pickup), 0));
    }
}
