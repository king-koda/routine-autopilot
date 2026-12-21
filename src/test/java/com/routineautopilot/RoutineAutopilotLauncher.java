package com.routineautopilot;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class RoutineAutopilotLauncher
{
    public static void main(String[] args) throws Exception
    {
        DevelopmentClientInstance.replacePreviousClient();
        ExternalPluginManager.loadBuiltin(RoutineAutopilotPlugin.class);
        RuneLite.main(args);
    }
}
