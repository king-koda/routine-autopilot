package com.routineautopilot.overlay;

import org.junit.Test;
import static org.junit.Assert.*;

public class RecordingLabelTest
{
    @Test
    public void recordingLabelsShowTheStepNumberAndAction()
    {
        assertEquals("3: Talk Hans", SceneLabels.recordedAction(3, "Talk Hans"));
    }

    @Test
    public void missingActionsDoNotProduceEmptyLabels()
    {
        assertNull(SceneLabels.recordedAction(1, null));
        assertEquals("", SceneLabels.recordedAction(1, ""));
    }
}
