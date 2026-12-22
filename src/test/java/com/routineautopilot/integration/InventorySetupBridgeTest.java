package com.routineautopilot.integration;

import com.google.gson.Gson;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.*;

public class InventorySetupBridgeTest
{
    @Test
    public void completesWhenAllRequiredItemsAreOwnedEvenWithExtraItems()
    {
        Map<Integer, Integer> expectedInventory = Map.of(100, 2);
        Map<Integer, Integer> expectedEquipment = Map.of(200, 1);
        Map<Integer, Integer> inventory = Map.of(100, 2, 200, 1, 300, 1);

        assertTrue(InventorySetupBridge.findMissingItemIds(expectedInventory, expectedEquipment,
            inventory, Map.of()).isEmpty());
    }

    @Test
    public void waitsUntilEveryRequiredCopyIsOwned()
    {
        assertEquals(Set.of(100), InventorySetupBridge.findMissingItemIds(Map.of(100, 2), Map.of(100, 1),
            Map.of(100, 1), Map.of(100, 1)));
    }

    @Test
    public void readsSavedSlotsWhenBankFilteringIsDisabled()
    {
        String setup = "{\"name\":\"Slayer\",\"fb\":false,\"inv\":[null,{\"id\":123},{\"id\":123}],"
            + "\"eq\":[{\"id\":456},null]}";
        InventorySetupBridge.SetupContents contents = InventorySetupBridge.parseSavedContents(setup, "Slayer", new Gson());

        assertNotNull(contents);
        assertEquals(Arrays.asList(123, 123), contents.inventory);
        assertEquals(Arrays.asList(456), contents.equipment);
    }

    @Test
    public void rejectsMissingOrMismatchedSavedSetups()
    {
        Gson gson = new Gson();
        assertNull(InventorySetupBridge.parseSavedContents(null, "Slayer", gson));
        assertNull(InventorySetupBridge.parseSavedContents("invalid", "Slayer", gson));
        assertNull(InventorySetupBridge.parseSavedContents("{\"name\":\"Other\",\"inv\":[],\"eq\":[]}", "Slayer", gson));
        assertNull(InventorySetupBridge.parseSavedContents("{\"name\":\"Slayer\",\"inv\":[]}", "Slayer", gson));
    }

    @Test
    public void ignoresEmptySlotsAndCountsRepeatedItemIds()
    {
        Map<Integer, Integer> items = InventorySetupBridge.quantities(Arrays.asList(-1, 0, 123, 123, 456, null));

        assertEquals(2, items.size());
        assertEquals(Integer.valueOf(2), items.get(123));
        assertEquals(Integer.valueOf(1), items.get(456));
    }
}
