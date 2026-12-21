package com.routineautopilot.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class RoutineCategoryTest
{
    @Test
    public void scopedCategoriesOnlyAppearForTheirEntryType()
    {
        RoutineCategory category = new RoutineCategory();
        category.isSubroutineCategory = true;
        assertTrue(category.isAvailableFor(true));
        assertFalse(category.isAvailableFor(false));

        category.isSubroutineCategory = false;
        assertTrue(category.isAvailableFor(false));
        assertFalse(category.isAvailableFor(true));
    }

    @Test
    public void existingUnscopedCategoriesRemainAvailableInBothSections()
    {
        RoutineCategory category = new RoutineCategory();
        assertTrue(category.isAvailableFor(true));
        assertTrue(category.isAvailableFor(false));
    }
}
