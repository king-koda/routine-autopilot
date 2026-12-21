package com.routineautopilot;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class RoutineAutopilotLauncher
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(RoutineAutopilotPlugin.class);
        RuneLite.main(args);
    }
}
