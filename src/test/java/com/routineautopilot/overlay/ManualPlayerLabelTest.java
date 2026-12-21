package com.routineautopilot.overlay;

import com.routineautopilot.model.RoutineStep;
import org.junit.Test;
import static org.junit.Assert.*;

public class ManualPlayerLabelTest
{
    @Test
    public void marksManualStepsForConfirmation()
    {
        RoutineStep step = new RoutineStep();
        step.requiresManualResolution = true;

        assertEquals("(Confirm) Talk Hans", SceneLabels.playerText(step, "Talk Hans"));
    }

    @Test
    public void leavesAutomaticStepsUnchanged()
    {
        assertEquals("Talk Hans", SceneLabels.playerText(new RoutineStep(), "Talk Hans"));
    }
}
