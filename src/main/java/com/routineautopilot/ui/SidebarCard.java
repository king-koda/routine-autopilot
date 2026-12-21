package com.routineautopilot.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

class SidebarCard extends JPanel
{
    private final Color background;
    private final Color outline;
    private boolean isSelected;
    private Color selectionColor = Color.WHITE;

    SidebarCard(LayoutManager layout, Color background, Color outline)
    {
        super(layout);
        this.background = background;
        this.outline = outline;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    }

    void setSelected(boolean isSelected, Color selectionColor)
    {
        this.isSelected = isSelected;
        this.selectionColor = selectionColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        Graphics2D drawing = (Graphics2D) graphics.create();
        drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawing.setColor(background);
        drawing.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        drawing.setColor(outline);
        drawing.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        if (isSelected)
        {
            drawing.setColor(selectionColor);
            drawing.setStroke(new java.awt.BasicStroke(1.5f, java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND, 0, new float[]{3, 3}, 0));
            drawing.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 9, 9);
        }
        drawing.dispose();
        super.paintComponent(graphics);
    }
}
