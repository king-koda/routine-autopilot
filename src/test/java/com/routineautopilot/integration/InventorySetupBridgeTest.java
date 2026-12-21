package com.routineautopilot.integration;

import java.util.Arrays;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.*;

public class InventorySetupBridgeTest
{
    @Test
    public void ignoresEmptySlotsAndCountsRepeatedItemIds()
    {
        Map<Integer, Integer> items = InventorySetupBridge.quantities(Arrays.asList(-1, 0, 123, 123, 456, null));

        assertEquals(2, items.size());
        assertEquals(Integer.valueOf(2), items.get(123));
        assertEquals(Integer.valueOf(1), items.get(456));
    }
}
