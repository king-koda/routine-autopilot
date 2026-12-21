package com.routineautopilot.recording;

import com.routineautopilot.model.StepType;

import net.runelite.api.MenuAction;

public class StepClassifier
{
    public static StepType classify(MenuAction action)
    {
        if (action == null)
        {
            return StepType.OTHER;
        }
        String name = action.name();
        if (action == MenuAction.WALK)
        {
            return StepType.WALK;
        }
        if (name.contains("NPC"))
        {
            return StepType.NPC;
        }
        if (name.contains("GAME_OBJECT"))
        {
            return StepType.OBJECT;
        }
        if (name.contains("GROUND_ITEM"))
        {
            return StepType.GROUND_ITEM;
        }
        if (name.startsWith("ITEM_") || name.equals("WIDGET_USE_ON_ITEM") || name.equals("WIDGET_TARGET_ON_ITEM"))
        {
            return StepType.ITEM;
        }
        if (name.startsWith("WIDGET_") || name.startsWith("CC_OP"))
        {
            return StepType.WIDGET;
        }
        return StepType.OTHER;
    }

    public static boolean shouldRecord(MenuAction action)
    {
        return action != null && action != MenuAction.CANCEL
            && action != MenuAction.UNKNOWN && !action.name().startsWith("EXAMINE")
            && !action.name().startsWith("RUNELITE") && classify(action) != StepType.OTHER;
    }
}
