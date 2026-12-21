package com.routineautopilot.playback;

import com.routineautopilot.conditions.ConditionEvaluator;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.lang.reflect.Proxy;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConditionalPlaybackTest
{
    @Test
    public void incompleteGroupsCannotMatchEvenWhenOneChildMatches()
    {
        RoutineCondition group = new RoutineCondition();
        group.kind = RoutineCondition.Kind.ANY;
        group.children.add(variableCondition(3));
        group.children.add(new RoutineCondition());

        assertEquals(ConditionEvaluator.Result.UNKNOWN, ConditionEvaluator.evaluate(group, clientWithVariable(3)));
    }

    @Test
    public void editingAConditionPausesPlaybackAndNavigation()
    {
        RoutineStep first = action();
        RoutineStep second = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(first, second));
        guide.setConditionEditorOpen(true);

        assertFalse(guide.prepareCurrentStep(clientWithVariable(3)));
        guide.skipCurrent();
        guide.navigateToStep(1);
        assertSame(first, guide.getCurrentStep());

        guide.setConditionEditorOpen(false);
        guide.skipCurrent();
        assertSame(second, guide.getCurrentStep());
    }

    @Test
    public void navigatingBackToAnIfKeepsItSelectedUntilContinued()
    {
        RoutineStep condition = action();
        condition.type = StepType.IF_CONDITION;
        condition.condition = variableCondition(5);
        RoutineStep body = action();
        RoutineStep end = action();
        end.type = StepType.END_IF;
        RoutineStep after = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(condition, body, end, after));
        assertTrue(guide.prepareCurrentStep(clientWithVariable(5)));
        assertSame(body, guide.getCurrentStep());

        guide.navigateToStep(0);
        assertFalse(guide.prepareCurrentStep(clientWithVariable(5)));
        assertSame(condition, guide.getCurrentStep());
        guide.skipCurrent();
        assertTrue(guide.prepareCurrentStep(clientWithVariable(5)));
        assertSame(body, guide.getCurrentStep());
    }

    @Test
    public void continuingANavigatedIfStillEvaluatesItsCondition()
    {
        RoutineStep condition = action();
        condition.type = StepType.IF_CONDITION;
        condition.condition = variableCondition(5);
        RoutineStep end = action();
        end.type = StepType.END_IF;
        RoutineStep after = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(condition, action(), end, after));
        guide.navigateToStep(0);
        guide.skipCurrent();

        assertTrue(guide.prepareCurrentStep(clientWithVariable(3)));
        assertSame(after, guide.getCurrentStep());
    }

    @Test
    public void falseRunConditionSkipsOnlyItsStep()
    {
        RoutineStep conditional = action();
        conditional.condition = variableCondition(5);
        RoutineStep next = action();
        Routine routine = routine(conditional, next);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine);

        assertTrue(guide.prepareCurrentStep(clientWithVariable(3)));
        assertSame(next, guide.getCurrentStep());
    }

    @Test
    public void branchSkipsTheConfiguredNumberOfSteps()
    {
        RoutineStep branch = new RoutineStep();
        branch.type = StepType.BRANCH_CONDITION;
        branch.condition = variableCondition(5);
        branch.skipWhenFalse = 2;
        RoutineStep destination = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(branch, action(), action(), destination));

        assertTrue(guide.prepareCurrentStep(clientWithVariable(3)));
        assertSame(destination, guide.getCurrentStep());
    }

    @Test
    public void waitConditionHoldsUntilItMatches()
    {
        RoutineStep wait = new RoutineStep();
        wait.type = StepType.WAIT_CONDITION;
        wait.condition = variableCondition(5);
        RoutineStep next = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(wait, next));

        assertFalse(guide.prepareCurrentStep(clientWithVariable(3)));
        assertSame(wait, guide.getCurrentStep());
        assertTrue(guide.prepareCurrentStep(clientWithVariable(5)));
        assertSame(next, guide.getCurrentStep());
    }

    @Test
    public void unavailableConditionDoesNotSkipSteps()
    {
        RoutineStep branch = new RoutineStep();
        branch.type = StepType.BRANCH_CONDITION;
        branch.condition = variableCondition(5);
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(branch, action()));

        assertFalse(guide.prepareCurrentStep(null));
        assertSame(branch, guide.getCurrentStep());
    }

    @Test
    public void groupsUseAllAnyAndNot()
    {
        RoutineCondition group = new RoutineCondition();
        group.children.add(variableCondition(3));
        group.children.add(variableCondition(5));
        Client client = clientWithVariable(3);

        assertEquals(ConditionEvaluator.Result.FALSE, ConditionEvaluator.evaluate(group, client));
        group.kind = RoutineCondition.Kind.ANY;
        assertEquals(ConditionEvaluator.Result.TRUE, ConditionEvaluator.evaluate(group, client));
        group.kind = RoutineCondition.Kind.NOT;
        group.children.remove(1);
        assertEquals(ConditionEvaluator.Result.FALSE, ConditionEvaluator.evaluate(group, client));
    }

    @Test
    public void falseIfSkipsTheEntireNestedBlock()
    {
        RoutineStep outer = action();
        outer.type = StepType.IF_CONDITION;
        outer.condition = variableCondition(5);
        RoutineStep inner = action();
        inner.type = StepType.IF_CONDITION;
        inner.condition = variableCondition(3);
        RoutineStep end = action();
        end.type = StepType.END_IF;
        RoutineStep destination = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(outer, inner, action(), end, end, destination));

        assertTrue(guide.prepareCurrentStep(clientWithVariable(3)));
        assertSame(destination, guide.getCurrentStep());
    }

    @Test
    public void trueIfEntersTheBlockAndContinuesAfterEnd()
    {
        RoutineStep condition = action();
        condition.type = StepType.IF_CONDITION;
        condition.condition = variableCondition(3);
        RoutineStep body = action();
        RoutineStep end = action();
        end.type = StepType.END_IF;
        RoutineStep destination = action();
        RoutineGuide guide = new RoutineGuide();
        guide.start(routine(condition, body, end, destination));

        assertTrue(guide.prepareCurrentStep(clientWithVariable(3)));
        assertSame(body, guide.getCurrentStep());
        guide.next();
        assertTrue(guide.prepareCurrentStep(clientWithVariable(3)));
        assertSame(destination, guide.getCurrentStep());
    }

    private RoutineCondition variableCondition(int expected)
    {
        RoutineCondition condition = new RoutineCondition();
        condition.kind = RoutineCondition.Kind.VARP;
        condition.id = 1;
        condition.value = expected;
        condition.comparison = RoutineCondition.Comparison.EQUAL;
        return condition;
    }

    private Client clientWithVariable(int value)
    {
        return (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, arguments) ->
            {
                if (method.getName().equals("getGameState"))
                {
                    return GameState.LOGGED_IN;
                }
                if (method.getName().equals("getVarpValue"))
                {
                    return value;
                }
                throw new UnsupportedOperationException(method.getName());
            });
    }

    private RoutineStep action()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.NPC;
        return step;
    }

    private Routine routine(RoutineStep... steps)
    {
        Routine routine = new Routine();
        java.util.Collections.addAll(routine.steps, steps);
        return routine;
    }
}
