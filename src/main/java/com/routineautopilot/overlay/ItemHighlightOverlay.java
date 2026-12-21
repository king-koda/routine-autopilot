package com.routineautopilot.overlay;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.interaction.DialogueOutcomes;
import com.routineautopilot.interaction.InventoryActions;
import com.routineautopilot.interaction.ShopWidgets;
import com.routineautopilot.interaction.SpellWidgets;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.playback.RoutineGuide;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.FontMetrics;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class ItemHighlightOverlay extends Overlay
{
    private final Client client;
    private final RoutineAutopilotPlugin plugin;

    @Inject
    ItemHighlightOverlay(Client client, RoutineAutopilotPlugin plugin)
    {
        this.client = client;
        this.plugin = plugin;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (plugin.isRecordingActive())
        {
            RoutineStep recent = plugin.getRecentRecordingClick();
            java.util.Set<String> displayedWidgets = new java.util.HashSet<>();
            java.util.List<RoutineStep> steps = plugin.getRecordedPreviewSteps();
            for (int index = steps.size() - 1; index >= 0; index--)
            {
                RoutineStep step = steps.get(index);
                String widgetKey = step.widgetId + ":" + step.widgetIndex + ":" + step.actionItemId;
                if (step != recent && displayedWidgets.add(widgetKey))
                {
                    drawRecordedWidget(graphics, step);
                }
            }
            drawRecordedWidget(graphics, recent);
            return null;
        }
        RoutineGuide guide = plugin.getGuide();
        RoutineStep step = guide.getCurrentStep();
        if (step == null)
        {
            return null;
        }
        if (DialogueOutcomes.isDialogueChoice(step))
        {
            Widget choice = DialogueOutcomes.findHighlight(client, step);
            if (choice != null && choice.getBounds() != null)
            {
                Rectangle bounds = choice.getBounds();
                graphics.setColor(new Color(255, 190, 65, 220));
                graphics.setStroke(new BasicStroke(3));
                graphics.draw(bounds);
            }
            return null;
        }
        if (step.type == StepType.LOAD_SETUP)
        {
            for (int itemId : plugin.getInventorySetupBridge().getMissingItemIds())
            {
                highlightActionItem(graphics, InterfaceID.Bankmain.ITEMS, itemId, "Withdraw");
            }
            return null;
        }
        if (ShopWidgets.isPurchase(step) || ShopWidgets.isQuantitySelection(step))
        {
            Widget target = ShopWidgets.isQuantitySelection(step)
                ? ShopWidgets.findQuantitySelection(client, step) : ShopWidgets.findPurchase(client, step);
            if (target != null && target.getBounds() != null && !target.getBounds().isEmpty())
            {
                graphics.setColor(new Color(255, 190, 65, 220));
                graphics.setStroke(new BasicStroke(3));
                Rectangle bounds = target.getBounds();
                graphics.draw(bounds);
                SceneLabels.drawCentered(graphics, ShopWidgets.actionLabel(step), (int) bounds.getCenterX(),
                    bounds.y - graphics.getFontMetrics().getHeight() - 4);
            }
            return null;
        }
        if (SpellWidgets.isSpellStep(step))
        {
            Widget spell = SpellWidgets.findSpell(client, step);
            Widget highlight = spell == null ? SpellWidgets.findMagicTab(client) : spell;
            if (highlight != null)
            {
                graphics.setColor(new Color(255, 190, 65, 220));
                graphics.setStroke(new BasicStroke(3));
                graphics.draw(highlight.getBounds());
            }
            return null;
        }
        if (InventoryActions.isBankAction(step))
        {
            int container = step.widgetId >>> 16 == net.runelite.api.gameval.InterfaceID.BANKMAIN
                ? InterfaceID.Bankmain.ITEMS : InterfaceID.Bankside.ITEMS;
            highlightActionItem(graphics, container, step.widgetItemId, step.option);
            return null;
        }
        int actionItemId = InventoryActions.getItemId(step);
        if (actionItemId > 0)
        {
            highlightActionItem(graphics, InterfaceID.Inventory.ITEMS, actionItemId, step.option);
        }
        return null;
    }

    private void drawRecordedWidget(Graphics2D graphics, RoutineStep step)
    {
        if (step == null)
        {
            return;
        }
        int itemId = InventoryActions.getItemId(step);
        if (itemId > 0)
        {
            highlightActionItem(graphics, InterfaceID.Inventory.ITEMS, itemId, step.option);
            return;
        }
        if (step.type != StepType.WIDGET || step.widgetId <= 0)
        {
            return;
        }
        Widget widget = client.getWidget(step.widgetId);
        if (widget == null || widget.isHidden())
        {
            return;
        }
        if (step.widgetIndex >= 0 && widget.getChild(step.widgetIndex) != null)
        {
            widget = widget.getChild(step.widgetIndex);
        }
        Rectangle bounds = widget.getBounds();
        if (widget.isHidden() || bounds == null || bounds.isEmpty())
        {
            return;
        }
        graphics.setColor(new Color(255, 190, 65, 220));
        graphics.setStroke(new BasicStroke(3));
        graphics.draw(bounds);
        SceneLabels.drawCentered(graphics, step.option, (int) bounds.getCenterX(),
            bounds.y - graphics.getFontMetrics().getHeight() - 4);
    }

    private void highlightActionItem(Graphics2D graphics, int container, int itemId, String action)
    {
        Widget inventory = client.getWidget(container);
        if (inventory == null || inventory.isHidden() || inventory.getChildren() == null)
        {
            return;
        }
        for (Widget item : inventory.getChildren())
        {
            if (item == null || item.isHidden() || item.getItemId() != itemId)
            {
                continue;
            }
            Rectangle bounds = item.getBounds();
            if (bounds == null || bounds.isEmpty())
            {
                continue;
            }
            graphics.setColor(new Color(255, 190, 65, 220));
            graphics.setStroke(new BasicStroke(3));
            graphics.draw(bounds);
            if (action != null && !action.isEmpty())
            {
                FontMetrics metrics = graphics.getFontMetrics();
                int textX = bounds.x + (bounds.width - metrics.stringWidth(action)) / 2;
                int textY = bounds.y + bounds.height + metrics.getAscent();
                graphics.setColor(new Color(0, 0, 0, 210));
                graphics.fillRect(textX - 2, textY - metrics.getAscent(),
                    metrics.stringWidth(action) + 4, metrics.getHeight());
                graphics.setColor(new Color(255, 190, 65));
                graphics.drawString(action, textX, textY);
            }
            return;
        }
    }

}
