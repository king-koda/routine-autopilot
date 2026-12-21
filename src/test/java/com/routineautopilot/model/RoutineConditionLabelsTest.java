package com.routineautopilot.model;

import com.google.gson.Gson;
import org.junit.Test;
import static org.junit.Assert.*;

public class RoutineConditionLabelsTest
{
    @Test
    public void displaysReadableConditionNames()
    {
        assertEquals("Inventory item", RoutineCondition.Kind.INVENTORY_ITEM.toString());
        assertEquals("Nearby NPC", RoutineCondition.Kind.NPC_NEAR.toString());
        assertEquals("At least", RoutineCondition.Comparison.AT_LEAST.toString());
    }

    @Test
    public void keepsStoredEnumNamesCompatible()
    {
        Gson gson = new Gson();
        RoutineCondition condition = gson.fromJson(
            "{\"kind\":\"INVENTORY_ITEM\",\"comparison\":\"AT_LEAST\",\"id\":995}", RoutineCondition.class);

        assertEquals(RoutineCondition.Kind.INVENTORY_ITEM, condition.kind);
        assertTrue(gson.toJson(condition).contains("\"INVENTORY_ITEM\""));
    }
}
