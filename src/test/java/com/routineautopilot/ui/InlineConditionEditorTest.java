package com.routineautopilot.ui;

import com.routineautopilot.model.RoutineCondition;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

public class InlineConditionEditorTest
{
    @Test
    public void locationChecksUseTileAndRadiusWithoutAComparison()
    {
        RoutineCondition location = new RoutineCondition();
        location.kind = RoutineCondition.Kind.LOCATION;
        location.comparison = RoutineCondition.Comparison.EQUAL;
        location.value = 1;
        location.radius = 7;

        RoutineCondition normalized = InlineConditionEditor.normalizeLocationChecks(location);
        assertTrue(InlineConditionEditor.isStandardLocationCheck(normalized));
        assertEquals(7, normalized.radius);
    }

    @Test
    public void preservesAnOutsideLocationCheckAsNot()
    {
        RoutineCondition location = new RoutineCondition();
        location.kind = RoutineCondition.Kind.LOCATION;
        location.comparison = RoutineCondition.Comparison.EQUAL;
        location.value = 0;

        RoutineCondition normalized = InlineConditionEditor.normalizeLocationChecks(location);
        assertEquals(RoutineCondition.Kind.NOT, normalized.kind);
        assertTrue(InlineConditionEditor.isStandardLocationCheck(normalized.children.get(0)));
    }

    @Test
    public void preservesUnusualLegacyLocationComparisons()
    {
        RoutineCondition location = new RoutineCondition();
        location.kind = RoutineCondition.Kind.LOCATION;
        location.comparison = RoutineCondition.Comparison.AT_LEAST;
        location.value = 0;

        RoutineCondition normalized = InlineConditionEditor.normalizeLocationChecks(location);
        assertEquals(0, normalized.value);
        assertFalse(InlineConditionEditor.isStandardLocationCheck(normalized));
    }

    @Test
    public void keepsSpecialisedChecksOutOfNewConditions()
    {
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.SKILL_LEVEL));
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.SLAYER_REMAINING));
    }

    @Test
    public void findsNamedInterfacesByNameAndId()
    {
        int bankId = net.runelite.api.gameval.InterfaceID.BANKMAIN;
        assertTrue(InterfaceChoices.search("bank").stream().anyMatch(choice -> choice.id == bankId));
        assertTrue(InterfaceChoices.search(String.valueOf(bankId)).stream().anyMatch(choice -> choice.id == bankId));
    }

    @Test
    public void representsSavedNotEqualChecksAsNegatedEquality()
    {
        RoutineCondition group = new RoutineCondition();
        RoutineCondition item = new RoutineCondition();
        item.kind = RoutineCondition.Kind.INVENTORY_ITEM;
        item.comparison = RoutineCondition.Comparison.NOT_EQUAL;
        item.id = 42;
        group.children.add(item);

        RoutineCondition converted = InlineConditionEditor.convertNotEqualConditions(group);
        RoutineCondition negation = converted.children.get(0);

        assertEquals(RoutineCondition.Kind.NOT, negation.kind);
        assertEquals(RoutineCondition.Comparison.EQUAL, negation.children.get(0).comparison);
        assertEquals(42, negation.children.get(0).id);
        assertTrue(converted.isValid(0));
    }

    @Test
    public void offersGenericInventoryConditions()
    {
        assertTrue(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.INVENTORY_ITEM));
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.INVENTORY_CLUE_SCROLL));
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.INVENTORY_HERB_SEED));
    }

    @Test
    public void keepsGroupOperatorsAndInternalGameVariablesOutOfConditionChoices()
    {
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.ALL));
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.ANY));
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.NOT));
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.VARBIT));
        assertFalse(InlineConditionEditor.CONDITION_TYPES.contains(RoutineCondition.Kind.VARP));
    }
}
