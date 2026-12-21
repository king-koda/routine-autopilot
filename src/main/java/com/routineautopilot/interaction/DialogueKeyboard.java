package com.routineautopilot.interaction;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetID;
import net.runelite.api.widgets.WidgetInfo;
import net.runelite.client.input.KeyListener;

public class DialogueKeyboard implements KeyListener
{
    public static class Selection
    {
        public final String choice;
        public final boolean isContinue;
        public final int widgetId;
        public final String previousDialogue;

        Selection(String choice, boolean isContinue, int widgetId, String previousDialogue)
        {
            this.choice = choice;
            this.isContinue = isContinue;
            this.widgetId = widgetId;
            this.previousDialogue = previousDialogue;
        }
    }

    static class Snapshot
    {
        final List<String> choices;
        final int widgetId;
        final String previousDialogue;

        Snapshot(List<String> choices, int widgetId, String previousDialogue)
        {
            this.choices = choices;
            this.widgetId = widgetId;
            this.previousDialogue = previousDialogue;
        }

        Selection select(int keyCode)
        {
            if (!choices.isEmpty())
            {
                int index = keyCode - KeyEvent.VK_1;
                if (index < 0 || index >= choices.size())
                {
                    return null;
                }
                return new Selection(choices.get(index), false, widgetId, previousDialogue);
            }
            return keyCode == KeyEvent.VK_SPACE
                ? new Selection(null, true, widgetId, previousDialogue) : null;
        }
    }

    private final Consumer<Selection> onSelection;
    private volatile Snapshot snapshot;

    public DialogueKeyboard(Consumer<Selection> onSelection)
    {
        this.onSelection = onSelection;
    }

    public void update(Client client, boolean shouldObserve)
    {
        snapshot = shouldObserve && client.getVarcIntValue(net.runelite.api.gameval.VarClientID.MESLAYERMODE) == 0
            ? capture(client) : null;
    }

    static Snapshot capture(Client client)
    {
        Widget options = client.getWidget(WidgetInfo.DIALOG_OPTION_OPTIONS);
        if (options != null && !options.isHidden())
        {
            List<Widget> widgets = new ArrayList<>();
            Widget[] children = options.getChildren();
            if (children != null)
            {
                for (Widget child : children)
                {
                    if (child != null && !child.isHidden() && DialogueOutcomes.firstText(child) != null)
                    {
                        widgets.add(child);
                    }
                }
            }
            widgets.sort(Comparator.comparingInt(Widget::getIndex));
            List<String> choices = new ArrayList<>();
            for (Widget widget : widgets)
            {
                choices.add(DialogueOutcomes.firstText(widget));
            }
            if (!choices.isEmpty())
            {
                return new Snapshot(choices, options.getId(), DialogueOutcomes.dialogueText(client));
            }
            return null;
        }
        for (int group : new int[]{WidgetID.DIALOG_NPC_GROUP_ID, WidgetID.DIALOG_PLAYER_GROUP_ID,
            WidgetID.DIALOG_SPRITE_GROUP_ID})
        {
            Widget root = client.getWidget(group, 0);
            if (root != null && !root.isHidden())
            {
                String dialogue = DialogueOutcomes.dialogueText(client);
                if (!dialogue.isEmpty())
                {
                    return new Snapshot(new ArrayList<>(), group << 16, dialogue);
                }
            }
        }
        return null;
    }

    @Override
    public void keyPressed(KeyEvent event)
    {
        Snapshot current = snapshot;
        if (current == null)
        {
            return;
        }
        Selection selection = current.select(event.getKeyCode());
        if (selection != null)
        {
            onSelection.accept(selection);
        }
    }

    @Override
    public void keyReleased(KeyEvent event)
    {
    }

    @Override
    public void keyTyped(KeyEvent event)
    {
    }
}
