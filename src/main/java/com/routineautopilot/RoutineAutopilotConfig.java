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

    @ConfigItem(keyName = "suggestMatchingRoutines", name = "Suggest matching routines",
        description = "Show optional prompts when a routine's conditions or starting action match")
    default boolean suggestMatchingRoutines()
    {
        return true;
    }

    @ConfigItem(keyName = "suggestSlayerRoutines", name = "Suggest Slayer routines",
        description = "Offer matching saved routines when you receive a new Slayer assignment")
    default boolean suggestSlayerRoutines()
    {
        return true;
    }

    @ConfigItem(keyName = "suggestHunterRoutines", name = "Suggest Hunter routines",
        description = "Offer matching routines when a Hunter rumour is identified")
    default boolean suggestHunterRoutines()
    {
        return true;
    }

    @ConfigItem(keyName = "suggestBountyRoutines", name = "Suggest bounty routines",
        description = "Offer matching routines when you accept a Sailing bounty")
    default boolean suggestBountyRoutines()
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
