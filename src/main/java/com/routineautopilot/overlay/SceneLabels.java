package com.routineautopilot.overlay;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

class SceneLabels
{
    private static final Color TEXT_COLOR = new Color(255, 190, 65);
    private static final Color BACKGROUND = new Color(0, 0, 0, 190);

    static void drawCentered(Graphics2D graphics, String text, int centerX, int topY)
    {
        drawCentered(graphics, text, centerX, topY, TEXT_COLOR);
    }

    static void drawCentered(Graphics2D graphics, String text, int centerX, int topY, Color textColor)
    {
        if (text == null || text.isEmpty())
        {
            return;
        }
        FontMetrics metrics = graphics.getFontMetrics();
        int textX = centerX - metrics.stringWidth(text) / 2;
        graphics.setColor(BACKGROUND);
        graphics.fillRoundRect(textX - 4, topY - 2, metrics.stringWidth(text) + 8, metrics.getHeight() + 4, 4, 4);
        graphics.setColor(textColor);
        graphics.drawString(text, textX, topY + metrics.getAscent());
    }

    static String recordedAction(int stepNumber, String action)
    {
        if (action == null || action.isEmpty() || stepNumber < 1)
        {
            return action;
        }
        return stepNumber + ": " + action;
    }

    static String playerText(RoutineStep step, String action)
    {
        if (step == null || !step.requiresManualResolution || action == null || action.isEmpty())
        {
            return action;
        }
        return "(Confirm) " + action;
    }

    static String actionText(RoutineStep step)
    {
        if (step == null)
        {
            return "";
        }
        if (step.type == StepType.NPC && "Talk-to".equalsIgnoreCase(step.option))
        {
            return "Talk " + step.target;
        }
        return step.describe();
    }
}
