package com.routineautopilot.ui;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.awt.Color;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;

class LoopRangeColumn extends SidebarColumn
{
    private static final int LANE_SPACING = 29;
    private static final Color[] LINE_COLORS = {
        new Color(240, 190, 80), new Color(109, 190, 205), new Color(177, 145, 218)
    };
    private static final Color BADGE_BACKGROUND = new Color(49, 47, 43);

    private final List<LoopRange> ranges;
    private final Map<Integer, Component> rows = new HashMap<>();
    private final int railPadding;
    private final LoopRange preview;

    LoopRangeColumn(List<RoutineStep> steps, LoopRange preview)
    {
        this.preview = preview;
        ranges = findRanges(steps, preview);
        int lanes = ranges.stream().mapToInt(range -> range.lane + 1).max().orElse(0);
        railPadding = lanes == 0 ? 0 : lanes * LANE_SPACING + 2;
        setBorder(BorderFactory.createEmptyBorder(0, railPadding, 0, 0));
    }

    void updatePreviewIterations(int iterations)
    {
        if (preview != null)
        {
            preview.displayIterations = iterations;
            repaint();
        }
    }

    void addRow(int index, Component row)
    {
        rows.put(index, row);
        add(row);
    }

    static class LoopRange
    {
        final int start;
        final int end;
        int displayIterations;
        int lane;

        LoopRange(int start, int end, int iterations)
        {
            this.start = start;
            this.end = end;
            this.displayIterations = iterations;
        }
    }

    static List<LoopRange> findRanges(List<RoutineStep> steps, LoopRange preview)
    {
        List<LoopRange> ranges = new ArrayList<>();
        List<Integer> laneEnds = new ArrayList<>();
        for (int index = 0; index < steps.size(); index++)
        {
            RoutineStep step = steps.get(index);
            if (step.type != StepType.LOOP || step.loopBackSteps < 1 || step.loopBackSteps > index)
            {
                continue;
            }
            addRange(ranges, laneEnds, new LoopRange(index - step.loopBackSteps, index, step.loopIterations));
        }
        if (preview != null && preview.start >= 0 && preview.end >= preview.start)
        {
            addRange(ranges, laneEnds, preview);
        }
        return ranges;
    }

    private static void addRange(List<LoopRange> ranges, List<Integer> laneEnds, LoopRange range)
    {
        int lane = 0;
        while (lane < laneEnds.size() && laneEnds.get(lane) >= range.start)
        {
            lane++;
        }
        if (lane == laneEnds.size())
        {
            laneEnds.add(range.end);
        }
        else
        {
            laneEnds.set(lane, range.end);
        }
        range.lane = lane;
        ranges.add(range);
    }

    @Override
    protected void paintChildren(Graphics graphics)
    {
        super.paintChildren(graphics);
        if (railPadding == 0)
        {
            return;
        }
        Graphics2D drawing = (Graphics2D) graphics.create();
        drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (LoopRange range : ranges)
        {
            drawRange(drawing, range);
        }
        drawing.dispose();
    }

    private void drawRange(Graphics2D drawing, LoopRange range)
    {
        Component first = null;
        Component last = null;
        for (int index = range.start; index <= range.end; index++)
        {
            Component row = rows.get(index);
            if (row != null)
            {
                if (first == null)
                {
                    first = row;
                }
                last = row;
            }
        }
        if (first == null || last == null)
        {
            return;
        }
        int top = first.getY() + 7;
        int bottom = last.getY() + last.getHeight() - 7;
        if (bottom <= top)
        {
            return;
        }
        int railX = railPadding - 15 - range.lane * LANE_SPACING;
        Color lineColor = LINE_COLORS[range.lane % LINE_COLORS.length];
        drawing.setColor(lineColor);
        drawing.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawing.drawLine(railX, top, railX, bottom);
        drawing.drawLine(railX, bottom, railX + 5, bottom);
        // The arrow points back toward the start of the loop.
        drawing.drawLine(railX, top, railX - 4, top + 5);
        drawing.drawLine(railX, top, railX + 4, top + 5);

        String count = range.displayIterations == 0 ? "∞" : "×" + range.displayIterations;
        int width = Math.min(LANE_SPACING - 2, drawing.getFontMetrics().stringWidth(count) + 6);
        int height = drawing.getFontMetrics().getHeight() + 2;
        int badgeX = railX - width / 2;
        int badgeY = (top + bottom - height) / 2;
        drawing.setColor(BADGE_BACKGROUND);
        drawing.fillRoundRect(badgeX, badgeY, width, height, 8, 8);
        drawing.setColor(lineColor);
        drawing.drawString(count, railX - drawing.getFontMetrics().stringWidth(count) / 2,
            badgeY + drawing.getFontMetrics().getAscent() + 1);
    }
}
