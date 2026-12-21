package com.routineautopilot.integration;

import com.google.gson.Gson;
import java.util.Arrays;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.*;

public class InventorySetupBridgeTest
{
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
