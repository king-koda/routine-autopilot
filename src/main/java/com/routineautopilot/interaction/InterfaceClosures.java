package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetID;
import net.runelite.api.widgets.WidgetModalMode;

public class InterfaceClosures
{
    private static final int[] COMMON_GROUPS = {
        InterfaceID.SHOPMAIN, InterfaceID.BANKMAIN, WidgetID.DIALOG_NPC_GROUP_ID,
        WidgetID.DIALOG_OPTION_GROUP_ID, WidgetID.DIALOG_PLAYER_GROUP_ID, WidgetID.DIALOG_SPRITE_GROUP_ID
    };

    public static boolean shouldRecord(int group, int modalMode)
    {
        if (group == InterfaceID.SHOPSIDE || group == InterfaceID.BANKSIDE
            || group == InterfaceID.FARMING_TOOLS_SIDE)
        {
            return false;
        }
        return modalMode != WidgetModalMode.NON_MODAL || isCommonGroup(group);
    }

    public static boolean isCloseClick(MenuOptionClicked event)
    {
        return event.getMenuAction() == MenuAction.WIDGET_CLOSE
            || "Close".equalsIgnoreCase(net.runelite.client.util.Text.removeTags(event.getMenuOption()));
    }

    public static int findOpenGroup(Client client, MenuOptionClicked event)
    {
        Widget clicked = event.getMenuEntry().getWidget();
        int clickedGroup = clicked == null ? event.getParam1() >>> 16 : clicked.getId() >>> 16;
        if (isCommonGroup(clickedGroup) && isOpen(client, clickedGroup))
        {
            return clickedGroup;
        }
        for (int group : COMMON_GROUPS)
        {
            if (isOpen(client, group))
            {
                return group;
            }
        }
        return -1;
    }

    public static boolean isOpen(Client client, int group)
    {
        Widget root = client.getWidget(group, 0);
        if (root != null && !root.isHidden())
        {
            return true;
        }
        if (group == InterfaceID.SHOPMAIN)
        {
            Widget items = client.getWidget(InterfaceID.Shopmain.ITEMS);
            return items != null && !items.isHidden();
        }
        if (group == InterfaceID.BANKMAIN)
        {
            Widget items = client.getWidget(InterfaceID.Bankmain.ITEMS);
            return items != null && !items.isHidden();
        }
        return false;
    }

    public static boolean isLegacyCloseStep(RoutineStep step)
    {
        return step != null && step.type != StepType.CLOSE_INTERFACE
            && ("WIDGET_CLOSE".equals(step.menuAction) || "Close".equalsIgnoreCase(step.option));
    }

    private static boolean isCommonGroup(int group)
    {
        for (int commonGroup : COMMON_GROUPS)
        {
            if (group == commonGroup)
            {
                return true;
            }
        }
        return false;
    }

    public static String nameOf(int group)
    {
        if (group == InterfaceID.BANKMAIN)
        {
            return "bank";
        }
        if (group == InterfaceID.SHOPMAIN)
        {
            return "shop";
        }
        if (group == WidgetID.DIALOG_NPC_GROUP_ID || group == WidgetID.DIALOG_PLAYER_GROUP_ID
            || group == WidgetID.DIALOG_OPTION_GROUP_ID || group == WidgetID.DIALOG_SPRITE_GROUP_ID)
        {
            return "dialogue";
        }
        return "interface";
    }
}
