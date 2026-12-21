package com.routineautopilot.interaction;

import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.*;

public class InventoryChangesTest
{
    @Test
    public void droppingAHammerDoesNotConfirmBuyingOne()
    {
        Map<Integer, Integer> before = Map.of(1, 2, 2, 100);
        Map<Integer, Integer> after = Map.of(1, 1, 2, 100);

        assertFalse(InventoryChanges.increased(before, after, 1));
        assertTrue(InventoryChanges.decreased(before, after, 1));
    }

    @Test
    public void buyingRequiresThePurchasedItemToIncrease()
    {
        Map<Integer, Integer> before = Map.of(1, 1, 2, 100);
        Map<Integer, Integer> after = Map.of(1, 2, 2, 90);

        assertTrue(InventoryChanges.increased(before, after, 1));
        assertFalse(InventoryChanges.decreased(before, after, 1));
        assertFalse(InventoryChanges.increased(before, after, 3));
    }

    @Test
    public void droppingOneLeavesTheRemainingCopiesAlone()
    {
        Map<Integer, Integer> before = Map.of(6034, 10);
        Map<Integer, Integer> after = Map.of(6034, 9);

        assertTrue(InventoryChanges.decreasedBy(before, after, 6034, 1));
        assertFalse(InventoryChanges.decreasedBy(before, Map.of(6034, 8), 6034, 1));
    }

    @Test
    public void spendingCoinsAloneDoesNotConfirmAPurchase()
    {
        assertFalse(InventoryChanges.increased(Map.of(1, 1, 2, 100), Map.of(1, 1, 2, 90), 1));
    }
}
