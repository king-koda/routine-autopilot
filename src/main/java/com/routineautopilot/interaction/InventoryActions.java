package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.recording.StepClassifier;

import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

public class InventoryActions
{
    public static int getItemId(RoutineStep step)
    {
        if (step.type == StepType.ITEM)
        {
            return step.actionItemId > 0 ? step.actionItemId : step.targetId;
        }
        if (step.type == StepType.WIDGET && step.widgetId >>> 16 == InterfaceID.INVENTORY
            && step.widgetItemId > 0)
        {
            return step.widgetItemId;
        }
        return -1;
    }

    public static int getItemId(MenuOptionClicked event)
    {
        Widget widget = event.getMenuEntry().getWidget();
        if (widget != null && widget.getItemId() > 0)
        {
            return widget.getItemId();
        }
        int itemId = event.getMenuEntry().getItemId();
        if (itemId > 0)
        {
            return itemId;
        }
        return StepClassifier.classify(event.getMenuAction()) == StepType.ITEM ? event.getId() : -1;
    }

    public static boolean isBankAction(RoutineStep step)
    {
        if (step.type != StepType.WIDGET || step.widgetItemId <= 0 || step.option == null)
        {
            return false;
        }
        int group = step.widgetId >>> 16;
        return (group == InterfaceID.BANKMAIN && step.option.startsWith("Withdraw"))
            || (group == InterfaceID.BANKSIDE && step.option.startsWith("Deposit"));
    }

    public static boolean isDrop(RoutineStep step)
    {
        return step != null && "Drop".equalsIgnoreCase(step.option)
            && (step.type == StepType.ITEM || step.type == StepType.WIDGET);
    }
}
