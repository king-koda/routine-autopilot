package com.routineautopilot.overlay;

import com.routineautopilot.model.RoutineCondition;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.*;

public class ConditionInstructionsTest
{
    @Test
    public void describesNestedGroupsAndLocationRadius()
    {
        RoutineCondition location = new RoutineCondition();
        location.kind = RoutineCondition.Kind.LOCATION;
        location.x = 2965;
        location.y = 3339;
        location.plane = 1;
        location.radius = 7;
        RoutineCondition item = new RoutineCondition();
        item.kind = RoutineCondition.Kind.INVENTORY_ITEM;
        item.id = 1;
        RoutineCondition alternatives = new RoutineCondition();
        alternatives.kind = RoutineCondition.Kind.ANY;
        alternatives.children.add(item);
        alternatives.children.add(location);
        RoutineCondition all = new RoutineCondition();
        all.children.add(location);
        all.children.add(alternatives);

        List<String> lines = ConditionInstructions.lines(all, (kind, id) -> "Hammer");
        assertTrue(lines.contains("All of:"));
        assertTrue(lines.contains("  Within 7 tiles of (2965, 3339, plane 1)"));
        assertTrue(lines.contains("  AND Any of:"));
        assertTrue(lines.contains("    Inventory: Hammer at least 1"));
        assertTrue(lines.contains("    OR Within 7 tiles of (2965, 3339, plane 1)"));
    }

    @Test
    public void describesNegatedLocationAndUnknownNames()
    {
        RoutineCondition location = new RoutineCondition();
        location.kind = RoutineCondition.Kind.LOCATION;
        location.comparison = RoutineCondition.Comparison.EQUAL;
        location.value = 0;
        assertTrue(ConditionInstructions.lines(location, (kind, id) -> null).get(1).startsWith("Not: Within"));

        RoutineCondition item = new RoutineCondition();
        item.kind = RoutineCondition.Kind.INVENTORY_ITEM;
        item.id = 42;
        assertEquals("Inventory: ID 42 at least 1", ConditionInstructions.lines(item, (kind, id) -> null).get(1));
    }
}
