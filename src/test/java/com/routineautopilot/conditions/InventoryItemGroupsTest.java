package com.routineautopilot.conditions;

import com.routineautopilot.model.RoutineCondition.Kind;
import org.junit.Test;
import static org.junit.Assert.*;

public class InventoryItemGroupsTest
{
    @Test
    public void matchesClueScrollsAcrossTiers()
    {
        assertTrue(InventoryItemGroups.matches(Kind.INVENTORY_CLUE_SCROLL, "Clue scroll (easy)"));
        assertTrue(InventoryItemGroups.matches(Kind.INVENTORY_CLUE_SCROLL, "Clue scroll (master)"));
        assertFalse(InventoryItemGroups.matches(Kind.INVENTORY_CLUE_SCROLL, "Clue scroll box (easy)"));
    }

    @Test
    public void matchesHerbSeedsWithoutMatchingOtherSeeds()
    {
        assertTrue(InventoryItemGroups.matches(Kind.INVENTORY_HERB_SEED, "Ranarr seed"));
        assertTrue(InventoryItemGroups.matches(Kind.INVENTORY_HERB_SEED, "Dwarf weed seed"));
        assertFalse(InventoryItemGroups.matches(Kind.INVENTORY_HERB_SEED, "Oak seed"));
    }
}
