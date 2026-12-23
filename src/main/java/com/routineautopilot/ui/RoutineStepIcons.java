package com.routineautopilot.ui;

import com.routineautopilot.interaction.ActionText;
import com.routineautopilot.interaction.InventoryActions;
import com.routineautopilot.interaction.SpellWidgets;
import com.routineautopilot.model.RoutineStep;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.skillcalculator.skills.MagicAction;
import net.runelite.client.util.AsyncBufferedImage;

public class RoutineStepIcons
{
    private final ItemManager itemManager;
    private final SpriteManager spriteManager;

    @Inject
    RoutineStepIcons(ItemManager itemManager, SpriteManager spriteManager)
    {
        this.itemManager = itemManager;
        this.spriteManager = spriteManager;
    }

    JLabel createLabel(RoutineStep step, Color color)
    {
        JLabel label = new JLabel(new SidebarIcon(symbolFor(step), color));
        label.setToolTipText(step.describe());
        int itemId = InventoryActions.getItemId(step);
        if (itemId <= 0 && step.widgetItemId > 0)
        {
            itemId = step.widgetItemId;
        }
        if (itemId > 0)
        {
            AsyncBufferedImage image = itemManager.getImage(itemId);
            if (image != null)
            {
                label.setIcon(new StepImageIcon(image));
                image.onLoaded(() -> SwingUtilities.invokeLater(label::repaint));
            }
            return label;
        }
        if (SpellWidgets.isSpellStep(step) && step.target != null)
        {
            for (MagicAction spell : MagicAction.values())
            {
                if (ActionText.matches(spell.getName(), step.target))
                {
                    spriteManager.getSpriteAsync(spell.getSprite(), 0, image ->
                        SwingUtilities.invokeLater(() -> label.setIcon(new StepImageIcon(image))));
                    break;
                }
            }
        }
        return label;
    }

    private SidebarIcon.Symbol symbolFor(RoutineStep step)
    {
        if (SpellWidgets.isTeleportStep(step))
        {
            return SidebarIcon.Symbol.TELEPORT;
        }
        switch (step.type)
        {
            case IF_CONDITION:
                return SidebarIcon.Symbol.BRANCH;
            case END_IF:
                return SidebarIcon.Symbol.END_IF;
            case LOOP:
                return SidebarIcon.Symbol.LOOP;
            case SUBROUTINE_LINK:
                return SidebarIcon.Symbol.SUBROUTINE;
            case KILL_NPCS:
                return SidebarIcon.Symbol.NPC;
            case WAIT_SECONDS:
            case WAIT_CONDITION:
            case TIMER_ACTION:
                return SidebarIcon.Symbol.CLOCK;
            case WAIT_SLAYER:
                return SidebarIcon.Symbol.FOLDER;
            case LOAD_SETUP:
                return SidebarIcon.Symbol.INVENTORY;
            case WORLD_HOP:
                return SidebarIcon.Symbol.TELEPORT;
            case WALK:
                return SidebarIcon.Symbol.FOOTSTEPS;
            case NPC:
                return SidebarIcon.Symbol.NPC;
            case OBJECT:
                return SidebarIcon.Symbol.OBJECT;
            case ITEM:
            case WIDGET:
            case CLOSE_INTERFACE:
                return SidebarIcon.Symbol.INVENTORY;
            default:
                return SidebarIcon.Symbol.CURSOR;
        }
    }

    private static class StepImageIcon implements Icon
    {
        private final BufferedImage image;

        StepImageIcon(BufferedImage image)
        {
            this.image = image;
        }

        @Override
        public int getIconWidth()
        {
            return 26;
        }

        @Override
        public int getIconHeight()
        {
            return 26;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y)
        {
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawing.drawImage(image, x, y, 26, 26, component);
            drawing.dispose();
        }
    }
}
