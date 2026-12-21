package com.routineautopilot;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.playback.RoutineGuide;
import java.util.function.Consumer;
import net.runelite.api.Client;
import net.runelite.api.events.MenuOptionClicked;

class SuggestedActionProgress
{
    private final RoutineGuide guide;
    private final int actionIndex;

    private SuggestedActionProgress(RoutineGuide guide, int actionIndex)
    {
        this.guide = guide;
        this.actionIndex = actionIndex;
    }

    static SuggestedActionProgress track(RoutineGuide guide, Routine routine, RoutineStep action,
        Client client, MenuOptionClicked event)
    {
        if (action == null)
        {
            return null;
        }
        int actionIndex = routine.steps.indexOf(action);
        guide.start(routine);
        if (actionIndex < 0 || !guide.prepareCurrentStep(client) || guide.getCurrentStep() != action)
        {
            return null;
        }
        guide.onClick(client, event);
        if (!guide.isWaitingForAction() && guide.getStepIndex() == actionIndex && action.type != StepType.WALK)
        {
            return null;
        }
        return new SuggestedActionProgress(guide, actionIndex);
    }

    void observe(Consumer<RoutineGuide> observation)
    {
        if (!isComplete())
        {
            observation.accept(guide);
        }
    }

    void updatePosition(Client client)
    {
        if (isComplete() || client.getLocalPlayer() == null || !guide.prepareCurrentStep(client))
        {
            return;
        }
        guide.checkWalkingClick(client);
        guide.onPosition(client.getLocalPlayer().getWorldLocation());
        guide.checkSelection(client);
        guide.checkClosedInterface(client);
    }

    boolean isComplete()
    {
        return guide.getStepIndex() > actionIndex;
    }

    RoutineGuide getGuide()
    {
        return guide;
    }
}
