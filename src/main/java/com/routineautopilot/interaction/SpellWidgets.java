package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.Client;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetInfo;
import net.runelite.client.util.Text;

public class SpellWidgets
{
    private static final WidgetInfo[] MAGIC_TABS = {
        WidgetInfo.FIXED_VIEWPORT_MAGIC_TAB,
        WidgetInfo.RESIZABLE_VIEWPORT_MAGIC_TAB,
        WidgetInfo.RESIZABLE_VIEWPORT_BOTTOM_LINE_MAGIC_ICON
    };

    public static int getSpellWidgetId(MenuOptionClicked event)
    {
        Widget widget = event.getMenuEntry().getWidget();
        int widgetId = widget == null ? event.getParam1() : widget.getId();
        return isSpellWidget(widgetId) ? widgetId : 0;
    }

    static boolean isSpellWidget(int widgetId)
    {
        return widgetId >>> 16 == InterfaceID.MAGIC_SPELLBOOK;
    }

    public static boolean isSpellStep(RoutineStep step)
    {
        return step.spellWidgetId != 0
            || (step.type == StepType.WIDGET && "Cast".equalsIgnoreCase(step.option));
    }

    public static boolean isTeleportStep(RoutineStep step)
    {
        return step != null && isSpellStep(step) && step.target != null
            && step.target.toLowerCase(java.util.Locale.ROOT).contains("teleport");
    }

    public static Widget findSpell(Client client, RoutineStep step)
    {
        if (step.spellWidgetId != 0)
        {
            Widget spell = client.getWidget(step.spellWidgetId);
            return isVisible(spell) ? spell : null;
        }
        // Older recordings do not contain a widget ID. Match their spell name.
        for (int childId = 0; childId < 256; childId++)
        {
            Widget spell = client.getWidget(InterfaceID.MAGIC_SPELLBOOK, childId);
            if (isVisible(spell) && ActionText.matches(step.target, spell.getName()))
            {
                return spell;
            }
        }
        return null;
    }

    public static Widget findMagicTab(Client client)
    {
        for (WidgetInfo tab : MAGIC_TABS)
        {
            Widget widget = client.getWidget(tab);
            if (isVisible(widget))
            {
                return widget;
            }
        }
        return null;
    }

    private static boolean isVisible(Widget widget)
    {
        return widget != null && !widget.isHidden() && widget.getBounds() != null
            && !widget.getBounds().isEmpty();
    }
}
