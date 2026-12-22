package com.routineautopilot.ui;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.awt.Color;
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
    private static final int LANE_SPACING = 6;
    private static final Color LINE_COLOR = new Color(240, 190, 80);
    private static final Color BADGE_BACKGROUND = new Color(49, 47, 43);

    private final List<LoopRange> ranges;
    private final Map<Integer, Component> rows = new HashMap<>();
    private final int outlinePadding;
    private final LoopRange preview;

    LoopRangeColumn(List<RoutineStep> steps, LoopRange preview)
    {
        this.preview = preview;
        ranges = findRanges(steps, preview);
        int lanes = ranges.stream().mapToInt(range -> range.lane + 1).max().orElse(0);
        outlinePadding = lanes == 0 ? 0 : lanes * LANE_SPACING + 7;
        setBorder(BorderFactory.createEmptyBorder(lanes == 0 ? 0 : 12, outlinePadding,
            lanes == 0 ? 0 : 8, outlinePadding));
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
        if (outlinePadding == 0)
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
        Component first = rows.get(range.start);
        Component last = rows.get(range.end);
        if (last == null && range != preview)
        {
            // Saved loop markers are represented by the outline instead of a separate card.
            for (int index = range.end - 1; index >= range.start && last == null; index--)
            {
                last = rows.get(index);
            }
        }
        if (last == null)
        {
            return;
        }
        int top = first == null ? 3 : Math.max(3, first.getY() - 3 - range.lane * 3);
        int bottom = last.getY() + last.getHeight() + 3 + range.lane * 3;
        if (bottom <= top)
        {
            return;
        }
        int inset = 4 + range.lane * LANE_SPACING;
        int right = getWidth() - inset - 1;
        drawing.setColor(LINE_COLOR);
        drawing.setStroke(new java.awt.BasicStroke(1.6f));
        drawing.drawRoundRect(inset, top, right - inset, bottom - top, 12, 12);

        // The arrow points back up towards the first step of the range.
        int arrowY = top + 9;
        drawing.drawLine(inset, arrowY, inset - 3, arrowY + 5);
        drawing.drawLine(inset, arrowY, inset + 3, arrowY + 5);

        String count = range.displayIterations == 0 ? "∞" : "x" + range.displayIterations;
        int width = drawing.getFontMetrics().stringWidth(count) + 10;
        int height = drawing.getFontMetrics().getHeight() + 2;
        int badgeX = (inset + right - width) / 2;
        int badgeY = top - height / 2;
        drawing.setColor(BADGE_BACKGROUND);
        drawing.fillRoundRect(badgeX, badgeY, width, height, 8, 8);
        drawing.setColor(LINE_COLOR);
        drawing.drawString(count, badgeX + 5, badgeY + drawing.getFontMetrics().getAscent() + 1);
    }
}
