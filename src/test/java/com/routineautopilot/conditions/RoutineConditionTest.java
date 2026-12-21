package com.routineautopilot.conditions;

import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.ConditionalBlocks;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import org.junit.Test;
import static org.junit.Assert.*;

public class RoutineConditionTest
{
    @Test
    public void rejectsIfBlocksWithMissingOrEmptyNestedConditions()
    {
        RoutineStep ifStep = new RoutineStep();
        ifStep.type = StepType.IF_CONDITION;
        java.util.List<RoutineStep> steps = java.util.Collections.singletonList(ifStep);
        assertFalse(ConditionalBlocks.hasValidConditions(steps));

        ifStep.condition = new RoutineCondition();
        ifStep.condition.children.add(itemCondition(1));
        RoutineCondition nestedGroup = new RoutineCondition();
        ifStep.condition.children.add(nestedGroup);
        assertFalse(ConditionalBlocks.hasValidConditions(steps));

        nestedGroup.children.add(itemCondition(2));
        assertTrue(ConditionalBlocks.hasValidConditions(steps));
    }

    @Test
    public void rejectsEmptyGroupsAndMultipleNotChildren()
    {
        RoutineCondition condition = new RoutineCondition();
        assertFalse(condition.isValid(0));

        condition.kind = RoutineCondition.Kind.NOT;
        condition.children.add(itemCondition(1));
        assertTrue(condition.isValid(0));

        condition.children.add(itemCondition(2));
        assertFalse(condition.isValid(0));
    }

    @Test
    public void rejectsMissingItemIds()
    {
        RoutineCondition condition = new RoutineCondition();
        condition.kind = RoutineCondition.Kind.INVENTORY_ITEM;
        assertFalse(condition.isValid(0));

        condition.id = 1;
        assertTrue(condition.isValid(0));
    }

    @Test
    public void editingCopyDoesNotChangeOriginalChildren()
    {
        RoutineCondition original = new RoutineCondition();
        original.children.add(itemCondition(1));

        RoutineCondition copy = original.copy();
        copy.children.get(0).id = 2;

        assertEquals(1, original.children.get(0).id);
        assertEquals(2, copy.children.get(0).id);
    }

    private RoutineCondition itemCondition(int itemId)
    {
        RoutineCondition condition = new RoutineCondition();
        condition.kind = RoutineCondition.Kind.INVENTORY_ITEM;
        condition.id = itemId;
        return condition;
    }
}
