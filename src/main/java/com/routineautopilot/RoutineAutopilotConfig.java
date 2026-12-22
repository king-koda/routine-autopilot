package com.routineautopilot;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("routineautopilot")
public interface RoutineAutopilotConfig extends Config
{
    @ConfigItem(keyName = "teleportDiagnostics", name = "Teleport diagnostics",
        description = "Log teleport clicks and landing checks for troubleshooting")
    default boolean teleportDiagnostics()
    {
        return false;
    }

    @ConfigItem(keyName = "performanceDiagnostics", name = "Performance diagnostics",
        description = "Log slow plugin operations for troubleshooting. Turn off after testing.")
    default boolean performanceDiagnostics()
    {
        return false;
    }

    enum DefaultSuggestionAction
    {
        FIRST_ACTION("First recorded action"),
        NEVER("Never auto suggest"),
        CONDITION("Condition");

        private final String label;

        DefaultSuggestionAction(String label)
        {
            this.label = label;
        }

        @Override
        public String toString()
        {
            return label;
        }
    }

    @ConfigItem(keyName = "defaultSuggestionAction", name = "Default auto-suggest action",
        description = "Initial setting for new routines. Condition opens the IF editor when you play the routine.")
    default DefaultSuggestionAction defaultSuggestionAction()
    {
        return DefaultSuggestionAction.FIRST_ACTION;
    }

    @ConfigItem(keyName = "suggestMatchingRoutines", name = "Suggest matching routines",
        description = "Show optional prompts when a routine's conditions or starting action match")
    default boolean suggestMatchingRoutines()
    {
        return true;
    }

    @ConfigItem(keyName = "showCategoryNames", name = "Show category names",
        description = "Show names beside category icons in Recorded routines")
    default boolean showCategoryNames()
    {
        return false;
    }

    @Range(min = 0, max = 30)
    @ConfigItem(keyName = "walkingClickTolerance", name = "Walking click tolerance",
        description = "Tiles from an optional recorded walking click needed to skip it")
    default int walkingClickTolerance()
    {
        return 5;
    }
}
