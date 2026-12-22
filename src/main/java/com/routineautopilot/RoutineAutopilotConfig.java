package com.routineautopilot;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup("routineautopilot")
public interface RoutineAutopilotConfig extends Config
{
    @ConfigSection(name = "Auto-trigger", description = "Control when routines are offered",
        position = 0, closedByDefault = true)
    String autoTriggerSection = "autoTrigger";

    @ConfigSection(name = "Sidebar", description = "Routine library display settings",
        position = 1, closedByDefault = true)
    String sidebarSection = "sidebar";

    @ConfigSection(name = "Walking", description = "Walking guidance settings",
        position = 2, closedByDefault = true)
    String walkingSection = "walking";

    @ConfigSection(name = "Diagnostics", description = "Optional troubleshooting logs",
        position = 4, closedByDefault = true)
    String diagnosticsSection = "diagnostics";

    @ConfigSection(name = "Overlays", description = "Control visual guidance in the game scene",
        position = 3, closedByDefault = true)
    String overlaysSection = "overlays";

    @ConfigItem(keyName = "showRouteLines", name = "Show route lines", section = overlaysSection, position = 0,
        description = "Draw connecting lines during playback and between recorded scene clicks")
    default boolean showRouteLines()
    {
        return true;
    }

    @ConfigItem(keyName = "showRecordedSceneHistory", name = "Show recorded scene history", section = overlaysSection, position = 1,
        description = "Keep earlier nearby scene clicks and their labels visible while recording")
    default boolean showRecordedSceneHistory()
    {
        return true;
    }

    @ConfigItem(keyName = "showConditionAreas", name = "Show condition areas", section = overlaysSection, position = 2,
        description = "Draw tile areas and radii for location conditions. Condition text remains visible.")
    default boolean showConditionAreas()
    {
        return true;
    }

    @ConfigItem(keyName = "teleportDiagnostics", name = "Teleport diagnostics", section = diagnosticsSection, position = 0,
        description = "Log teleport clicks and landing checks for troubleshooting")
    default boolean teleportDiagnostics()
    {
        return false;
    }

    @ConfigItem(keyName = "performanceDiagnostics", name = "Performance diagnostics", section = diagnosticsSection, position = 1,
        description = "Log slow plugin operations for troubleshooting. Turn off after testing.")
    default boolean performanceDiagnostics()
    {
        return false;
    }

    enum DefaultSuggestionAction
    {
        FIRST_ACTION("On first recorded action"),
        NEVER("Never"),
        CONDITION("On condition");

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

    @ConfigItem(keyName = "defaultSuggestionAction", name = "Default auto-trigger", section = autoTriggerSection, position = 0,
        description = "Initial Auto-trigger setting for new routines. On condition requires an IF condition.")
    default DefaultSuggestionAction defaultSuggestionAction()
    {
        return DefaultSuggestionAction.FIRST_ACTION;
    }

    @ConfigItem(keyName = "suggestMatchingRoutines", name = "Enable auto-trigger suggestions", section = autoTriggerSection, position = 1,
        description = "Offer routines when their Auto-trigger matches")
    default boolean suggestMatchingRoutines()
    {
        return true;
    }

    @ConfigItem(keyName = "showCategoryNames", name = "Show category names", section = sidebarSection, position = 0,
        description = "Show names beside category icons in Saved routines")
    default boolean showCategoryNames()
    {
        return false;
    }

    @Range(min = 0, max = 30)
    @ConfigItem(keyName = "walkingClickTolerance", name = "Walking click tolerance", section = walkingSection, position = 0,
        description = "Tiles from an optional recorded walking click needed to skip it")
    default int walkingClickTolerance()
    {
        return 5;
    }
}
