package com.routineautopilot.interaction;

import com.routineautopilot.model.RecordedItem;
import com.routineautopilot.model.RoutineStep;

import java.util.Map;

public class InventoryChanges
{
    public static boolean increased(Map<Integer, Integer> before, Map<Integer, Integer> after, int itemId)
    {
        return isValid(before, after, itemId) && quantity(after, itemId) > quantity(before, itemId);
    }

    public static boolean increasedBy(Map<Integer, Integer> before, Map<Integer, Integer> after,
        int itemId, int expectedQuantity)
    {
        return isValid(before, after, itemId) && expectedQuantity > 0
            && quantity(after, itemId) - quantity(before, itemId) >= expectedQuantity;
    }

    public static int recordedPurchaseQuantity(RoutineStep step, int itemId)
    {
        if (step.inventory != null && step.inventoryAfter != null)
        {
            int before = step.inventory.stream().filter(item -> item.itemId == itemId)
                .mapToInt(item -> item.quantity).sum();
            int after = step.inventoryAfter.stream().filter(item -> item.itemId == itemId)
                .mapToInt(item -> item.quantity).sum();
            if (after > before)
            {
                return after - before;
            }
        }
        if (step.option != null && step.option.startsWith("Buy "))
        {
            try
            {
                return Math.max(1, Integer.parseInt(step.option.substring(4).trim()));
            }
            catch (NumberFormatException ignored)
            {
                return 1;
            }
        }
        return 1;
    }

    public static boolean decreased(Map<Integer, Integer> before, Map<Integer, Integer> after, int itemId)
    {
        return isValid(before, after, itemId) && quantity(after, itemId) < quantity(before, itemId);
    }

    public static boolean decreasedBy(Map<Integer, Integer> before, Map<Integer, Integer> after,
        int itemId, int expectedQuantity)
    {
        return isValid(before, after, itemId) && expectedQuantity > 0
            && quantity(before, itemId) - quantity(after, itemId) == expectedQuantity;
    }

    public static int recordedDropQuantity(RoutineStep step, int itemId)
    {
        if (step.inventory == null || step.inventoryAfter == null)
        {
            return 1;
        }
        int before = step.inventory.stream().filter(item -> item.itemId == itemId)
            .mapToInt(item -> item.quantity).sum();
        int after = step.inventoryAfter.stream().filter(item -> item.itemId == itemId)
            .mapToInt(item -> item.quantity).sum();
        return before > after ? before - after : 1;
    }

    public static boolean matchesRecordedChange(RoutineStep step, Map<Integer, Integer> before,
        Map<Integer, Integer> after)
    {
        if (before == null || after == null || step.inventory == null || step.inventoryAfter == null)
        {
            return false;
        }
        Map<Integer, Integer> recordedBefore = quantities(step.inventory);
        Map<Integer, Integer> recordedAfter = quantities(step.inventoryAfter);
        java.util.Set<Integer> itemIds = new java.util.HashSet<>(recordedBefore.keySet());
        itemIds.addAll(recordedAfter.keySet());
        boolean hasChange = false;
        for (int itemId : itemIds)
        {
            int expected = quantity(recordedAfter, itemId) - quantity(recordedBefore, itemId);
            if (expected == 0)
            {
                continue;
            }
            hasChange = true;
            int actual = quantity(after, itemId) - quantity(before, itemId);
            if (Integer.signum(actual) != Integer.signum(expected) || Math.abs(actual) < Math.abs(expected))
            {
                return false;
            }
        }
        return hasChange;
    }

    private static Map<Integer, Integer> quantities(java.util.List<RecordedItem> items)
    {
        Map<Integer, Integer> quantities = new java.util.HashMap<>();
        for (RecordedItem item : items)
        {
            quantities.merge(item.itemId, item.quantity, Integer::sum);
        }
        return quantities;
    }

    private static boolean isValid(Map<Integer, Integer> before, Map<Integer, Integer> after, int itemId)
    {
        return before != null && after != null && itemId > 0;
    }

    private static int quantity(Map<Integer, Integer> inventory, int itemId)
    {
        return inventory.getOrDefault(itemId, 0);
    }
}
