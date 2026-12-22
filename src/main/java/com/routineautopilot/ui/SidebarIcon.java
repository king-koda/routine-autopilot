package com.routineautopilot.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Icon;

public final class SidebarIcon implements Icon
{
    public enum Symbol { RECORD, PLAY, EDIT, TAG, DELETE, STOP, PREVIOUS, NEXT, JUMP, ADD,
        CURSOR, FOOTSTEPS, NPC, OBJECT, INVENTORY, TELEPORT, MORE, STAR, STAR_FILLED, EXPAND, COLLAPSE,
        FOLDER, IMPORT, EXPORT, EXTRACT, SUBROUTINE, FOLDER_ADD, LOOP, BRANCH, END_IF, CHECK,
        CONDITION_ADD, GROUP_ADD, SWORD, CLOCK, MULTI_SELECT, TRASH, SEARCH, SORT, REFRESH, EXTERNAL }

    private final Symbol symbol;
    private final Color color;

    SidebarIcon(Symbol symbol, Color color)
    {
        this.symbol = symbol;
        this.color = color;
    }

    @Override
    public int getIconWidth()
    {
        return 20;
    }

    @Override
    public int getIconHeight()
    {
        return 20;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y)
    {
        Graphics2D drawing = (Graphics2D) graphics.create();
        drawing.translate(x, y);
        drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawing.setColor(color);
        drawing.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (symbol)
        {
            case RECORD:
                drawing.draw(new java.awt.geom.Ellipse2D.Double(2.5, 2.5, 14, 14));
                drawing.fill(new java.awt.geom.Ellipse2D.Double(6, 6, 7, 7));
                break;
            case PLAY:
                fillPolygon(drawing, 6, 3, 17, 10, 6, 17);
                break;
            case TAG:
                drawing.drawPolygon(new int[]{3, 3, 10, 18, 12}, new int[]{4, 11, 18, 10, 4}, 5);
                drawing.drawOval(6, 7, 3, 3);
                break;
            case EDIT:
                drawing.drawPolygon(new int[]{4, 3, 7, 17, 14}, new int[]{13, 17, 16, 6, 3}, 5);
                drawing.drawLine(11, 6, 15, 10);
                break;
            case DELETE:
                drawing.drawLine(5, 5, 15, 15);
                drawing.drawLine(15, 5, 5, 15);
                break;
            case STOP:
                drawing.fillRoundRect(4, 4, 12, 12, 2, 2);
                break;
            case PREVIOUS:
                drawing.drawLine(13, 4, 7, 10);
                drawing.drawLine(7, 10, 13, 16);
                break;
            case NEXT:
                drawing.drawLine(7, 4, 13, 10);
                drawing.drawLine(13, 10, 7, 16);
                break;
            case CHECK:
                drawing.drawLine(3, 10, 8, 15);
                drawing.drawLine(8, 15, 17, 5);
                break;
            case CLOCK:
                drawing.drawOval(2, 2, 16, 16);
                drawing.drawLine(10, 5, 10, 10);
                drawing.drawLine(10, 10, 14, 12);
                break;
            case SEARCH:
                drawing.drawOval(3, 3, 11, 11);
                drawing.drawLine(12, 12, 18, 18);
                break;
            case SORT:
                drawing.drawLine(3, 5, 17, 5);
                drawing.drawLine(3, 10, 13, 10);
                drawing.drawLine(3, 15, 9, 15);
                break;
            case REFRESH:
                drawing.drawArc(3, 3, 14, 14, 35, 285);
                drawing.drawLine(13, 3, 17, 5);
                drawing.drawLine(17, 5, 17, 9);
                break;
            case EXTERNAL:
                drawing.drawRoundRect(3, 6, 11, 11, 2, 2);
                drawing.drawLine(9, 11, 17, 3);
                drawing.drawLine(12, 3, 17, 3);
                drawing.drawLine(17, 3, 17, 8);
                break;
            case SWORD:
                drawing.drawPolygon(new int[]{7, 9, 17, 18, 14}, new int[]{12, 14, 6, 2, 4}, 5);
                drawing.drawLine(5, 10, 11, 16);
                drawing.drawLine(7, 14, 3, 18);
                drawing.drawLine(2, 16, 5, 19);
                break;
            case BRANCH:
                drawing.drawRoundRect(7, 2, 6, 5, 2, 2);
                drawing.drawLine(10, 7, 10, 10);
                drawing.drawLine(5, 10, 15, 10);
                drawing.drawLine(5, 10, 5, 13);
                drawing.drawLine(15, 10, 15, 13);
                drawing.drawRoundRect(2, 13, 6, 5, 2, 2);
                drawing.drawRoundRect(12, 13, 6, 5, 2, 2);
                break;
            case CONDITION_ADD:
                drawing.drawRoundRect(6, 2, 6, 4, 2, 2);
                drawing.drawLine(9, 6, 9, 10);
                drawing.drawLine(4, 10, 14, 10);
                drawing.drawLine(4, 10, 4, 13);
                drawing.drawLine(14, 10, 14, 13);
                drawing.drawRoundRect(1, 13, 6, 5, 2, 2);
                drawing.drawRoundRect(11, 13, 6, 5, 2, 2);
                drawing.drawLine(17, 2, 17, 8);
                drawing.drawLine(14, 5, 19, 5);
                break;
            case GROUP_ADD:
                // Stacked layers with a separate plus, inspired by Lucide's layers-plus icon.
                drawing.drawPolygon(new int[]{2, 9, 16, 9}, new int[]{7, 3, 7, 11}, 4);
                drawing.drawLine(2, 11, 9, 15);
                drawing.drawLine(9, 15, 12, 13);
                drawing.drawLine(2, 15, 9, 19);
                drawing.drawLine(9, 19, 12, 17);
                drawing.drawLine(17, 12, 17, 18);
                drawing.drawLine(14, 15, 19, 15);
                break;
            case END_IF:
                drawing.drawLine(5, 4, 5, 15);
                drawing.drawLine(5, 15, 15, 15);
                drawing.drawLine(11, 12, 15, 15);
                drawing.drawLine(15, 15, 11, 18);
                break;
            case LOOP:
                drawing.drawLine(4, 8, 4, 6);
                drawing.drawLine(4, 6, 15, 6);
                drawing.drawLine(12, 3, 15, 6);
                drawing.drawLine(15, 6, 12, 9);
                drawing.drawLine(16, 12, 16, 14);
                drawing.drawLine(16, 14, 5, 14);
                drawing.drawLine(8, 11, 5, 14);
                drawing.drawLine(5, 14, 8, 17);
                break;
            case JUMP:
                drawing.drawLine(3, 15, 8, 10);
                drawing.drawLine(8, 10, 16, 10);
                drawing.drawLine(12, 6, 16, 10);
                drawing.drawLine(16, 10, 12, 14);
                break;
            case ADD:
                drawing.drawLine(10, 4, 10, 16);
                drawing.drawLine(4, 10, 16, 10);
                break;
            case CURSOR:
                drawing.drawPolygon(new int[]{4, 3, 8, 11, 13, 10, 16}, new int[]{3, 16, 12, 17, 16, 11, 9}, 7);
                break;
            case FOOTSTEPS:
                drawing.fillOval(3, 3, 5, 9);
                drawing.fillOval(4, 13, 4, 4);
                drawing.fillOval(12, 6, 5, 9);
                drawing.fillOval(13, 16, 4, 3);
                break;
            case NPC:
                drawing.drawOval(6, 2, 8, 9);
                drawing.drawArc(3, 11, 14, 12, 0, 180);
                break;
            case OBJECT:
                drawing.drawPolygon(new int[]{10, 17, 17, 10, 3, 3}, new int[]{2, 6, 14, 18, 14, 6}, 6);
                drawing.drawLine(3, 6, 10, 10);
                drawing.drawLine(17, 6, 10, 10);
                drawing.drawLine(10, 10, 10, 18);
                break;
            case INVENTORY:
                drawing.drawRoundRect(4, 6, 12, 12, 3, 3);
                drawing.drawArc(7, 2, 6, 8, 0, 180);
                drawing.drawRoundRect(7, 11, 6, 4, 2, 2);
                break;
            case TELEPORT:
                drawing.drawOval(3, 3, 14, 14);
                drawing.drawLine(10, 5, 7, 11);
                drawing.drawLine(7, 11, 12, 10);
                drawing.drawLine(12, 10, 9, 15);
                break;
            case MORE:
                drawing.fillOval(3, 8, 4, 4);
                drawing.fillOval(8, 8, 4, 4);
                drawing.fillOval(13, 8, 4, 4);
                break;
            case STAR:
            case STAR_FILLED:
                int[] starX = {10, 12, 18, 14, 15, 10, 5, 6, 2, 8};
                int[] starY = {2, 8, 8, 12, 18, 14, 18, 12, 8, 8};
                if (symbol == Symbol.STAR_FILLED)
                {
                    drawing.fillPolygon(starX, starY, starX.length);
                }
                else
                {
                    drawing.drawPolygon(starX, starY, starX.length);
                }
                break;
            case EXPAND:
                drawing.drawLine(5, 7, 10, 12);
                drawing.drawLine(10, 12, 15, 7);
                break;
            case COLLAPSE:
                drawing.drawLine(5, 12, 10, 7);
                drawing.drawLine(10, 7, 15, 12);
                break;
            case FOLDER:
                drawing.drawRoundRect(2, 6, 16, 11, 2, 2);
                drawing.drawLine(3, 6, 3, 3);
                drawing.drawLine(3, 3, 9, 3);
                drawing.drawLine(9, 3, 12, 6);
                break;
            case SUBROUTINE:
                drawing.drawRoundRect(3, 3, 10, 9, 2, 2);
                drawing.drawRoundRect(7, 8, 10, 9, 2, 2);
                break;
            case MULTI_SELECT:
                drawing.drawRoundRect(2, 2, 7, 7, 2, 2);
                drawing.drawRoundRect(11, 2, 7, 7, 2, 2);
                drawing.drawRoundRect(2, 11, 7, 7, 2, 2);
                drawing.drawRoundRect(11, 11, 7, 7, 2, 2);
                break;
            case TRASH:
                drawing.drawLine(3, 5, 17, 5);
                drawing.drawLine(7, 3, 13, 3);
                drawing.drawLine(5, 7, 6, 17);
                drawing.drawLine(6, 17, 14, 17);
                drawing.drawLine(14, 17, 15, 7);
                drawing.drawLine(9, 8, 9, 14);
                drawing.drawLine(11, 8, 11, 14);
                break;
            case FOLDER_ADD:
                drawing.drawRoundRect(2, 6, 16, 11, 2, 2);
                drawing.drawLine(3, 6, 3, 3);
                drawing.drawLine(3, 3, 9, 3);
                drawing.drawLine(9, 3, 12, 6);
                drawing.drawLine(10, 9, 10, 15);
                drawing.drawLine(7, 12, 13, 12);
                break;
            case EXTRACT:
                drawing.drawOval(2, 3, 6, 6);
                drawing.drawOval(2, 12, 6, 6);
                drawing.drawLine(7, 8, 17, 17);
                drawing.drawLine(7, 13, 17, 3);
                break;
            case IMPORT:
                drawing.drawLine(10, 2, 10, 13);
                drawing.drawLine(5, 9, 10, 14);
                drawing.drawLine(10, 14, 15, 9);
                drawing.drawLine(3, 17, 17, 17);
                break;
            case EXPORT:
                drawing.drawLine(10, 14, 10, 3);
                drawing.drawLine(5, 8, 10, 3);
                drawing.drawLine(10, 3, 15, 8);
                drawing.drawLine(3, 17, 17, 17);
                break;
        }
        drawing.dispose();
    }

    private void fillPolygon(Graphics2D drawing, int... coordinates)
    {
        Path2D shape = new Path2D.Float();
        shape.moveTo(coordinates[0], coordinates[1]);
        for (int index = 2; index < coordinates.length; index += 2)
        {
            shape.lineTo(coordinates[index], coordinates[index + 1]);
        }
        shape.closePath();
        drawing.fill(shape);
    }
}
