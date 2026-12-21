package com.routineautopilot.conditions;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class RoutineSuggestionMatchesTest
{
    @Test
    public void explicitAndLeadingConditionsTakePriorityOverTheFirstAction()
    {
        Routine routine = new Routine();
        RoutineStep teleport = new RoutineStep();
        teleport.type = StepType.WIDGET;
        teleport.target = "Falador Teleport";
        routine.steps.add(teleport);
        assertTrue(RoutineSuggestionMatches.usesFirstAction(routine));

        routine.suggestWhen = new RoutineCondition();
        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
        routine.isSuggestionEnabled = false;
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));

        routine.suggestWhen = null;
        RoutineStep condition = new RoutineStep();
        condition.type = StepType.IF_CONDITION;
        routine.steps.add(0, condition);
        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
    }

    @Test
    public void explicitTriggerSelectsOneSuggestionSourceWithoutDiscardingConditions()
    {
        Routine routine = routine("configured");
        RoutineStep first = new RoutineStep();
        first.type = StepType.WIDGET;
        routine.steps.add(first);
        RoutineCondition savedCondition = routine.suggestWhen;

        routine.suggestionTrigger = Routine.SuggestionTrigger.FIRST_ACTION;
        assertTrue(RoutineSuggestionMatches.usesFirstAction(routine));
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
        assertSame(savedCondition, routine.suggestWhen);

        routine.suggestionTrigger = Routine.SuggestionTrigger.CONDITION;
        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
        assertSame(savedCondition, RoutineSuggestionMatches.suggestionCondition(routine));

        routine.isSuggestionSilenced = true;
        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
    }

    @Test
    public void explicitConditionWithoutAConditionDoesNotFallBackToAction()
    {
        Routine routine = new Routine();
        routine.steps.add(new RoutineStep());
        routine.suggestionTrigger = Routine.SuggestionTrigger.CONDITION;

        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
    }

    @Test
    public void firstActionCanBeSelectedForARoutineWithAStartingIf()
    {
        Routine routine = new Routine();
        RoutineStep condition = new RoutineStep();
        condition.type = StepType.IF_CONDITION;
        RoutineStep action = new RoutineStep();
        action.type = StepType.NPC;
        routine.steps.add(condition);
        routine.steps.add(action);
        routine.suggestionTrigger = Routine.SuggestionTrigger.FIRST_ACTION;

        assertTrue(RoutineSuggestionMatches.usesFirstAction(routine));
        assertSame(action, RoutineSuggestionMatches.firstRecordedAction(routine));
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
    }

    @Test
    public void neverDisablesBothSuggestionSources()
    {
        Routine routine = routine("disabled");
        RoutineStep action = new RoutineStep();
        action.type = StepType.NPC;
        routine.steps.add(action);
        routine.suggestionTrigger = Routine.SuggestionTrigger.NEVER;

        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
    }

    @Test
    public void silencedAndReusableRoutinesNeverUseFirstActionSuggestions()
    {
        Routine routine = new Routine();
        routine.steps.add(new RoutineStep());
        routine.isSuggestionSilenced = true;
        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
        routine.isSuggestionSilenced = false;
        routine.isSubroutine = true;
        assertFalse(RoutineSuggestionMatches.usesFirstAction(routine));
    }

    @Test
    public void usesTheFirstIfUnlessSuggestionsAreSilenced()
    {
        Routine routine = new Routine();
        RoutineStep first = new RoutineStep();
        first.type = StepType.IF_CONDITION;
        first.condition = new RoutineCondition();
        first.condition.children.add(routine("rule").suggestWhen);
        routine.steps.add(first);

        assertSame(first.condition, RoutineSuggestionMatches.suggestionCondition(routine));
        routine.isSuggestionSilenced = true;
        assertNull(RoutineSuggestionMatches.suggestionCondition(routine));
    }

    @Test
    public void groupsNewMatchesAndWaitsForConditionsToChangeBeforeSuggestingAgain()
    {
        Routine clues = routine("clues");
        Routine herbs = routine("herbs");
        RoutineSuggestionMatches matches = new RoutineSuggestionMatches();
        List<Routine> routines = List.of(clues, herbs);

        assertEquals(routines, matches.update(routines, routine -> true));
        assertTrue(matches.update(routines, routine -> true).isEmpty());
        assertTrue(matches.update(routines, routine -> routine == clues).isEmpty());
        assertEquals(routines, matches.update(routines, routine -> true));
    }

    @Test
    public void ignoresDisabledOrIncompleteRules()
    {
        Routine disabled = routine("disabled");
        disabled.isSuggestionEnabled = false;
        Routine incomplete = routine("incomplete");
        incomplete.suggestWhen = new RoutineCondition();
        RoutineSuggestionMatches matches = new RoutineSuggestionMatches();

        assertTrue(matches.update(List.of(disabled, incomplete), routine -> true).isEmpty());
    }

    private Routine routine(String id)
    {
        Routine routine = new Routine();
        routine.id = id;
        routine.isSuggestionEnabled = true;
        routine.suggestWhen = new RoutineCondition();
        routine.suggestWhen.kind = RoutineCondition.Kind.INVENTORY_CLUE_SCROLL;
        return routine;
    }
}
