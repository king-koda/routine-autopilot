package com.routineautopilot;

import org.junit.Test;
import static org.junit.Assert.assertTrue;

public class RoutineAutopilotConfigTest
{
    @Test
    public void overlayGuidanceRemainsVisibleByDefault()
    {
        RoutineAutopilotConfig config = new RoutineAutopilotConfig() {};

        assertTrue(config.showRouteLines());
        assertTrue(config.showRecordedSceneHistory());
        assertTrue(config.showConditionAreas());
    }
}
