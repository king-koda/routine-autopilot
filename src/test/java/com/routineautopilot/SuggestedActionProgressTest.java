package com.routineautopilot;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.playback.RoutineGuide;
import java.util.concurrent.atomic.AtomicInteger;
import net.runelite.api.Client;
import net.runelite.api.events.MenuOptionClicked;
import org.junit.Test;

import static org.junit.Assert.*;

public class SuggestedActionProgressTest
{
    @Test
    public void retainsThePendingActionUntilItIsConfirmed()
    {
        Routine routine = new Routine();
        RoutineStep teleport = new RoutineStep();
        teleport.type = StepType.WIDGET;
        routine.steps.add(teleport);
        TrackingGuide guide = new TrackingGuide(teleport);

        SuggestedActionProgress progress = SuggestedActionProgress.track(guide, routine, teleport, null, null);

        assertNotNull(progress);
        assertFalse(progress.isComplete());
        assertTrue(progress.getGuide().isWaitingForAction());
        AtomicInteger observations = new AtomicInteger();
        progress.observe(ignored -> observations.incrementAndGet());
        assertEquals(1, observations.get());

        guide.confirm();
        assertTrue(progress.isComplete());
        progress.observe(ignored -> observations.incrementAndGet());
        assertEquals(1, observations.get());
    }

    @Test
    public void doesNotTreatAnUnconfirmedClickAsACompletedAction()
    {
        Routine routine = new Routine();
        RoutineStep action = new RoutineStep();
        action.type = StepType.NPC;
        routine.steps.add(action);
        TrackingGuide guide = new TrackingGuide(action);
        guide.acceptClick = false;

        assertNull(SuggestedActionProgress.track(guide, routine, action, null, null));
    }

    private static class TrackingGuide extends RoutineGuide
    {
        private final RoutineStep action;
        private int index;
        private boolean waiting;
        private boolean acceptClick = true;

        TrackingGuide(RoutineStep action)
        {
            this.action = action;
        }

        @Override
        public boolean prepareCurrentStep(Client client) { return true; }

        @Override
        public RoutineStep getCurrentStep() { return action; }

        @Override
        public int getStepIndex() { return index; }

        @Override
        public boolean isWaitingForAction() { return waiting; }

        @Override
        public void onClick(Client client, MenuOptionClicked event) { waiting = acceptClick; }

        void confirm()
        {
            waiting = false;
            index++;
        }
    }
}
