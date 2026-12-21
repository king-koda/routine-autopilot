package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetID;
import net.runelite.client.util.Text;

public class DialogueOutcomes
{
    private static final int[] GROUPS = {WidgetID.DIALOG_NPC_GROUP_ID, WidgetID.DIALOG_PLAYER_GROUP_ID,
        WidgetID.DIALOG_OPTION_GROUP_ID, WidgetID.DIALOG_SPRITE_GROUP_ID};

    public static boolean isDialogueGroup(int group)
    {
        for (int dialogueGroup : GROUPS)
        {
            if (group == dialogueGroup)
            {
                return true;
            }
        }
        return false;
    }

    public static boolean isDialogueChoice(RoutineStep step)
    {
        return step != null && step.type == StepType.WIDGET && isDialogueGroup(step.widgetId >>> 16);
    }

    public static boolean isContinue(MenuOptionClicked event)
    {
        return event.getMenuAction() == MenuAction.WIDGET_CONTINUE
            || "Continue".equalsIgnoreCase(Text.removeTags(event.getMenuOption()));
    }

    public static String clickedChoice(Client client, MenuOptionClicked event)
    {
        int widgetId = event.getParam1();
        if (widgetId >>> 16 != WidgetID.DIALOG_OPTION_GROUP_ID)
        {
            return null;
        }
        Widget parent = client.getWidget(widgetId);
        Widget child = parent == null ? null : parent.getChild(event.getParam0());
        String childText = firstText(child);
        if (childText != null)
        {
            return childText;
        }
        String widgetText = firstText(event.getMenuEntry().getWidget());
        if (widgetText != null)
        {
            return widgetText;
        }
        return null;
    }

    static String firstText(Widget widget)
    {
        if (widget == null || widget.isHidden())
        {
            return null;
        }
        String text = cleanText(widget.getText());
        if (!text.isEmpty())
        {
            return text;
        }
        Widget[] children = widget.getChildren();
        if (children == null)
        {
            return null;
        }
        for (Widget child : children)
        {
            String childText = firstText(child);
            if (childText != null)
            {
                return childText;
            }
        }
        return null;
    }

    static String cleanText(String text)
    {
        return text == null ? "" : Text.removeTags(text.replace("<br>", " "))
            .replace('\u00a0', ' ').trim().replaceAll("\\s+", " ");
    }

    public static boolean matchesChoice(String recorded, String current)
    {
        return !cleanText(recorded).isEmpty() && cleanText(recorded).equalsIgnoreCase(cleanText(current));
    }

    public static Widget findHighlight(Client client, RoutineStep step)
    {
        if (!isDialogueChoice(step))
        {
            return null;
        }
        boolean hasChoice = step.dialogueChoice != null && !step.dialogueChoice.isEmpty();
        if (!hasChoice && !step.dialogueContinue)
        {
            return null;
        }
        List<Widget> matches = new ArrayList<>();
        int group = hasChoice ? WidgetID.DIALOG_OPTION_GROUP_ID : step.widgetId >>> 16;
        for (int child = 0; child < 100; child++)
        {
            collectMatches(client.getWidget(group, child), step, matches);
        }
        Widget smallest = null;
        for (Widget widget : matches)
        {
            java.awt.Rectangle bounds = widget.getBounds();
            if (bounds == null || bounds.isEmpty())
            {
                continue;
            }
            if (smallest == null || bounds.getWidth() * bounds.getHeight()
                < smallest.getBounds().getWidth() * smallest.getBounds().getHeight())
            {
                smallest = widget;
            }
        }
        return smallest;
    }

    private static void collectMatches(Widget widget, RoutineStep step, List<Widget> matches)
    {
        if (widget == null || widget.isHidden())
        {
            return;
        }
        String text = cleanText(widget.getText());
        boolean isMatch = step.dialogueContinue
            ? isContinueText(text) : matchesChoice(step.dialogueChoice, text);
        if (isMatch)
        {
            matches.add(widget);
        }
        Widget[] children = widget.getChildren();
        if (children != null)
        {
            for (Widget child : children)
            {
                collectMatches(child, step, matches);
            }
        }
    }

    static boolean isContinueText(String text)
    {
        String normalized = cleanText(text).toLowerCase(Locale.ROOT);
        return normalized.equals("continue") || normalized.equals("click here to continue")
            || normalized.equals("click to continue") || normalized.equals("press space to continue");
    }

    public static String dialogueText(Client client)
    {
        StringBuilder text = new StringBuilder();
        for (int group : GROUPS)
        {
            for (int child = 0; child < 100; child++)
            {
                Widget widget = client.getWidget(group, child);
                if (widget != null && !widget.isHidden())
                {
                    appendText(widget, text);
                }
            }
        }
        return text.toString();
    }

    private static void appendText(Widget widget, StringBuilder text)
    {
        if (widget == null || widget.isHidden())
        {
            return;
        }
        String value = cleanText(widget.getText());
        if (!value.isEmpty())
        {
            text.append(widget.getId()).append('/').append(widget.getIndex()).append('=').append(value).append('|');
        }
        Widget[] children = widget.getChildren();
        if (children != null)
        {
            for (Widget child : children)
            {
                appendText(child, text);
            }
        }
    }
}
