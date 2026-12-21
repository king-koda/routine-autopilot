package com.routineautopilot.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

public class RoutineNavigationIcon
{
    private static final int SIZE = 16;
    private static final int SCALE = 6;

    public static BufferedImage create()
    {
        return create(SIZE);
    }

    public static BufferedImage create(int size)
    {
        BufferedImage artwork = new BufferedImage(SIZE * SCALE, SIZE * SCALE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D drawing = artwork.createGraphics();
        drawing.scale(SCALE, SCALE);
        drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawCompassCase(drawing);
        drawCompassDial(drawing);
        drawCompassNeedle(drawing);
        drawing.dispose();

        BufferedImage icon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D output = icon.createGraphics();
        output.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        output.drawImage(artwork, 0, 0, size, size, null);
        output.dispose();
        return icon;
    }

    private static void drawCompassCase(Graphics2D drawing)
    {
        drawing.setColor(new Color(91, 54, 22));
        drawing.fill(new Ellipse2D.Double(0, 0, 16, 16));
        drawing.setColor(new Color(218, 157, 49));
        drawing.fill(new Ellipse2D.Double(0.6, 0.6, 14.8, 14.8));
        drawing.setColor(new Color(255, 221, 139));
        drawing.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawing.drawArc(1, 1, 14, 14, 40, 135);
        drawing.setColor(new Color(112, 72, 30));
        drawing.fill(new Ellipse2D.Double(2, 2, 12, 12));
    }

    private static void drawCompassDial(Graphics2D drawing)
    {
        drawing.setColor(new Color(24, 53, 62));
        drawing.fill(new Ellipse2D.Double(2.6, 2.6, 10.8, 10.8));
        drawing.setColor(new Color(214, 177, 104));
        drawing.setStroke(new BasicStroke(0.65f));
        for (int mark = 0; mark < 12; mark++)
        {
            double angle = mark * Math.PI / 6;
            double innerRadius = mark % 3 == 0 ? 3.7 : 4.3;
            drawing.draw(new Line2D.Double(
                8 + Math.sin(angle) * innerRadius, 8 - Math.cos(angle) * innerRadius,
                8 + Math.sin(angle) * 5, 8 - Math.cos(angle) * 5));
        }
    }

    private static void drawCompassNeedle(Graphics2D drawing)
    {
        Graphics2D needle = (Graphics2D) drawing.create();
        needle.rotate(Math.toRadians(32), 8, 8);
        drawNeedleFace(needle, 8, 3.2, 6.1, 8, 8, 8, new Color(206, 140, 35));
        drawNeedleFace(needle, 8, 3.2, 8, 8, 9.9, 8, new Color(255, 220, 126));
        drawNeedleFace(needle, 8, 12.8, 6.1, 8, 8, 8, new Color(121, 143, 150));
        drawNeedleFace(needle, 8, 12.8, 8, 8, 9.9, 8, new Color(218, 222, 205));
        needle.setColor(new Color(91, 55, 22));
        needle.fill(new Ellipse2D.Double(7.1, 7.1, 1.8, 1.8));
        needle.setColor(new Color(255, 221, 139));
        needle.fill(new Ellipse2D.Double(7.5, 7.3, 1, 1));
        needle.dispose();
    }

    private static void drawNeedleFace(Graphics2D drawing, double firstX, double firstY,
        double secondX, double secondY, double thirdX, double thirdY, Color color)
    {
        Path2D face = new Path2D.Double();
        face.moveTo(firstX, firstY);
        face.lineTo(secondX, secondY);
        face.lineTo(thirdX, thirdY);
        face.closePath();
        drawing.setColor(color);
        drawing.fill(face);
    }
}
