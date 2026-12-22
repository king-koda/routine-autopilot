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
    private static final int LANE_WIDTH = 34;
    private static final Color LINE_COLOR = new Color(145, 218, 159);
    private static final Color BADGE_BACKGROUND = new Color(38, 66, 49);

    private final List<LoopRange> ranges;
    private final Map<Integer, Component> rows = new HashMap<>();
    private final int gutterWidth;
    private final LoopRange preview;

    LoopRangeColumn(List<RoutineStep> steps, LoopRange preview)
    {
        this.preview = preview;
        ranges = findRanges(steps, preview);
        int lanes = ranges.stream().mapToInt(range -> range.lane + 1).max().orElse(0);
        gutterWidth = lanes == 0 ? 0 : lanes * LANE_WIDTH + 4;
        setBorder(BorderFactory.createEmptyBorder(0, gutterWidth, 0, 0));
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
        if (gutterWidth == 0)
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
        if (last == null)
        {
            return;
        }
        int top = first == null ? 3 : first.getY() + first.getHeight() / 2;
        int bottom = last.getY() + last.getHeight() / 2;
        if (bottom <= top)
        {
            return;
        }
        int x = range.lane * LANE_WIDTH + LANE_WIDTH / 2;
        drawing.setColor(LINE_COLOR);
        drawing.drawLine(x, bottom, gutterWidth - 2, bottom);
        drawing.drawLine(x, top, x, bottom);
        if (first == null)
        {
            drawing.drawLine(x - 4, top + 5, x, top);
            drawing.drawLine(x, top, x + 4, top + 5);
        }
        else
        {
            drawing.drawLine(x, top, gutterWidth - 2, top);
            drawing.drawLine(gutterWidth - 7, top - 4, gutterWidth - 2, top);
            drawing.drawLine(gutterWidth - 7, top + 4, gutterWidth - 2, top);
        }
        String count = range.displayIterations == 0 ? "∞" : "×" + range.displayIterations;
        int width = drawing.getFontMetrics().stringWidth(count) + 6;
        int height = drawing.getFontMetrics().getHeight() + 2;
        int badgeX = Math.max(0, x - width / 2);
        int badgeY = (top + bottom - height) / 2;
        drawing.setColor(BADGE_BACKGROUND);
        drawing.fillRoundRect(badgeX, badgeY, width, height, 8, 8);
        drawing.setColor(LINE_COLOR);
        drawing.drawRoundRect(badgeX, badgeY, width, height, 8, 8);
        drawing.drawString(count, badgeX + 3, badgeY + drawing.getFontMetrics().getAscent() + 1);
    }
}
