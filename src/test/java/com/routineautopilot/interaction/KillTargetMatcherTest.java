package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import org.junit.Test;

import static org.junit.Assert.*;

public class KillTargetMatcherTest
{
    @Test
    public void convertsOnlyNpcAttackSteps()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        step.option = "Attack";
        assertTrue(KillTargetMatcher.isAttackStep(step));

        step.option = "Talk-to";
        assertFalse(KillTargetMatcher.isAttackStep(step));
        step.type = StepType.OBJECT;
        step.option = "Attack";
        assertFalse(KillTargetMatcher.isAttackStep(step));
    }

    @Test
    public void labelsTheRemainingCountWithAPluralName()
    {
        assertEquals("Kill 12 Abyssal demons", KillTargetMatcher.countLabel("Abyssal demon (level-124)", 12));
        assertEquals("Kill 1 Abyssal demon", KillTargetMatcher.countLabel("Abyssal demon", 1));
        assertEquals("Kill 3 Harpies", KillTargetMatcher.countLabel("Harpy", 3));
    }

    @Test
    public void removesInjectedCombatDetailsFromNames()
    {
        assertEquals("Hellhound", KillTargetMatcher.displayName("Hellhound (level-122) (Max Hit: 11)"));
    }

    @Test
    public void matchesNamedVariantsWithoutIncludingCombatLevels()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.KILL_NPCS;
        step.targetId = 123;
        step.target = "Abyssal demon (level-124)";

        assertTrue(KillTargetMatcher.matches(step, 123, "Abyssal demon"));
        assertTrue(KillTargetMatcher.matches(step, 456, "Abyssal demon"));
        assertFalse(KillTargetMatcher.matches(step, 789, "Abyssal sire"));
        assertEquals("Abyssal demon", KillTargetMatcher.displayName(step.target));
    }
}
