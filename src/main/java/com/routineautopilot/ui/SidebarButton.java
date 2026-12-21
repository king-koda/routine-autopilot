package com.routineautopilot.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.BorderFactory;

class SidebarButton extends JButton
{
    private final Color background;

    SidebarButton(String label, SidebarIcon.Symbol symbol, Color background, Color foreground)
    {
        super(label);
        setFont(getFont().deriveFont(15f));
        this.background = background;
        setForeground(foreground);
        if (symbol != null)
        {
            setIcon(new SidebarIcon(symbol, foreground));
        }
        setIconTextGap(6);
        setBorder(BorderFactory.createEmptyBorder(6, 7, 6, 7));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        Graphics2D drawing = (Graphics2D) graphics.create();
        drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fill = getModel().isPressed() ? background.darker()
            : getModel().isRollover() ? background.brighter() : background;
        drawing.setColor(fill);
        drawing.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
        if (hasFocus())
        {
            drawing.setColor(getForeground());
            drawing.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 8, 8);
        }
        drawing.dispose();
        super.paintComponent(graphics);
    }
}
