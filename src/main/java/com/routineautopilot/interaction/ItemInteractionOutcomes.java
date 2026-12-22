package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.Locale;
import java.util.List;
import java.util.Map;
import net.runelite.api.gameval.InterfaceID;

public class ItemInteractionOutcomes
{
    public static boolean isBankTransfer(RoutineStep step)
    {
        if (step == null || step.type != StepType.WIDGET || step.option == null)
        {
            return false;
        }
        int group = step.widgetId >>> 16;
        return (group == InterfaceID.BANKMAIN && step.option.startsWith("Withdraw"))
            || (group == InterfaceID.BANKSIDE && step.option.startsWith("Deposit"));
    }

    public static boolean isEquip(RoutineStep step)
    {
        if (step == null || step.option == null || (step.type != StepType.ITEM
            && !(step.type == StepType.WIDGET && step.widgetId >>> 16 == InterfaceID.INVENTORY)))
        {
            return false;
        }
        String option = step.option.toLowerCase(Locale.ROOT);
        return option.equals("wear") || option.equals("wield") || option.equals("equip");
    }

    public static boolean isUnequip(RoutineStep step)
    {
        return step != null && step.type == StepType.WIDGET && step.option != null
            && step.option.equalsIgnoreCase("Remove")
            && step.widgetId >>> 16 == InterfaceID.WORNITEMS;
    }

    public static boolean isGroundPickup(RoutineStep step)
    {
        return step != null && step.type == StepType.GROUND_ITEM && "Take".equalsIgnoreCase(step.option);
    }

    public static boolean isPickupAfterCombat(List<RoutineStep> steps, int index)
    {
        if (steps == null || index < 0 || index >= steps.size() || !isGroundPickup(steps.get(index)))
        {
            return false;
        }
        for (int previous = index - 1; previous >= 0; previous--)
        {
            RoutineStep step = steps.get(previous);
            if (step.type == StepType.KILL_NPCS
                || (step.type == StepType.NPC && "Attack".equalsIgnoreCase(step.option)))
            {
                return true;
            }
            if (step.type != StepType.WALK && !isGroundPickup(step))
            {
                return false;
            }
        }
        return false;
    }

    public static boolean matchesGroundPickup(RoutineStep step, int itemId, String option)
    {
        return isGroundPickup(step) && step.targetId > 0 && step.targetId == itemId
            && "Take".equalsIgnoreCase(option);
    }

    public static int itemId(RoutineStep step)
    {
        if (step == null)
        {
            return -1;
        }
        if (step.type == StepType.GROUND_ITEM)
        {
            return step.targetId;
        }
        if (step.widgetItemId > 0)
        {
            return step.widgetItemId;
        }
        return InventoryActions.getItemId(step);
    }

    static int transferQuantity(RoutineStep step, int itemId)
    {
        if (step.inventory != null && step.inventoryAfter != null)
        {
            int before = step.inventory.stream().filter(item -> item.itemId == itemId).mapToInt(item -> item.quantity).sum();
            int after = step.inventoryAfter.stream().filter(item -> item.itemId == itemId).mapToInt(item -> item.quantity).sum();
            if (before != after)
            {
                return Math.abs(after - before);
            }
        }
        if (step.option != null && step.option.contains("-"))
        {
            try
            {
                return Math.max(1, Integer.parseInt(step.option.substring(step.option.indexOf('-') + 1).trim()));
            }
            catch (NumberFormatException ignored)
            {
                return 1;
            }
        }
        return 1;
    }

    public static boolean confirmsBankTransfer(RoutineStep step, Map<Integer, Integer> before, Map<Integer, Integer> after)
    {
        int itemId = itemId(step);
        int quantity = transferQuantity(step, itemId);
        return step.option.startsWith("Withdraw")
            ? InventoryChanges.increasedBy(before, after, itemId, quantity)
            : InventoryChanges.decreasedBy(before, after, itemId, quantity);
    }
}
