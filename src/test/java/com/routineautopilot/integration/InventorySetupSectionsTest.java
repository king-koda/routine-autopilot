package com.routineautopilot.integration;

import com.google.gson.Gson;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.*;

public class InventorySetupSectionsTest
{
    @Test
    public void readsSetupNamesFromSections()
    {
        String sections = "[{\"name\":\"Slayer\",\"setups\":[\"Hellhounds\",\"Gargoyles\"]}]";
        Map<String, String> categories = InventorySetupSections.categoriesBySetup(sections, new Gson());

        assertEquals("Slayer", categories.get("Hellhounds"));
        assertEquals("Slayer", categories.get("Gargoyles"));
    }

    @Test
    public void missingOrMalformedSectionsLeaveSetupsUncategorised()
    {
        assertTrue(InventorySetupSections.categoriesBySetup(null, new Gson()).isEmpty());
        assertTrue(InventorySetupSections.categoriesBySetup("invalid json", new Gson()).isEmpty());
    }
}
