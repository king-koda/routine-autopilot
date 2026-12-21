package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.Client;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

public class ShopWidgets
{
    public static boolean isPurchase(RoutineStep step)
    {
        return step.type == StepType.WIDGET && step.option != null && step.option.startsWith("Buy")
            && step.target != null && !step.target.trim().isEmpty()
            && (step.widgetId == 0 || step.widgetId >>> 16 == InterfaceID.SHOPMAIN);
    }

    public static boolean isQuantitySelection(RoutineStep step)
    {
        return step.type == StepType.WIDGET && step.widgetId >>> 16 == InterfaceID.SHOPMAIN
            && step.option != null && step.option.startsWith("Buy")
            && (step.target == null || step.target.trim().isEmpty());
    }

    public static String actionLabel(RoutineStep step)
    {
        if (isQuantitySelection(step))
        {
            String quantity = step.option.replace("Buy-", "").replace("Buy ", "").trim();
            return "Select quantity " + quantity;
        }
        String option = step.option == null ? "Buy" : step.option.replace("Buy-", "Buy ");
        String target = step.target == null ? "" : step.target.replace('\u00a0', ' ').trim();
        return (option + " " + target).trim();
    }

    public static Widget findQuantitySelection(Client client, RoutineStep step)
    {
        Widget widget = client.getWidget(step.widgetId);
        return widget == null || widget.isHidden() ? null : widget;
    }

    public static int getItemId(MenuOptionClicked event)
    {
        Widget widget = event.getMenuEntry().getWidget();
        if (widget != null && widget.getItemId() > 0)
        {
            return widget.getItemId();
        }
        return event.getMenuEntry().getItemId();
    }

    public static Widget findPurchase(Client client, RoutineStep step)
    {
        if (step.widgetId == 0)
        {
            return findOlderPurchase(client, step);
        }
        Widget widget = client.getWidget(step.widgetId);
        if (widget == null || widget.isHidden())
        {
            return null;
        }
        if (widget.getItemId() == step.widgetItemId)
        {
            return widget;
        }
        Widget child = step.widgetIndex < 0 ? null : widget.getChild(step.widgetIndex);
        if (child != null && !child.isHidden() && child.getItemId() == step.widgetItemId)
        {
            return child;
        }
        Widget[] children = widget.getChildren();
        if (children == null)
        {
            return null;
        }
        for (Widget candidate : children)
        {
            if (candidate != null && !candidate.isHidden() && candidate.getItemId() == step.widgetItemId)
            {
                return candidate;
            }
        }
        return null;
    }
    private static Widget findOlderPurchase(Client client, RoutineStep step)
    {
        Widget items = client.getWidget(InterfaceID.Shopmain.ITEMS);
        if (items == null || items.isHidden() || items.getChildren() == null)
        {
            return null;
        }
        for (Widget item : items.getChildren())
        {
            if (item == null || item.isHidden() || item.getItemId() <= 0)
            {
                continue;
            }
            String itemName = client.getItemDefinition(item.getItemId()).getName();
            if (step.target != null && step.target.equalsIgnoreCase(Text.removeTags(itemName)))
            {
                return item;
            }
        }
        return null;
    }

}
