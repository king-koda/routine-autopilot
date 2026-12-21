package com.routineautopilot.ui;

import com.routineautopilot.model.Routine;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;

class LoopRangeEditor
{
    static class Selection
    {
        final int startIndex;
        final int endIndex;
        final int iterations;

        Selection(int startIndex, int endIndex, int iterations)
        {
            this.startIndex = startIndex;
            this.endIndex = endIndex;
            this.iterations = iterations;
        }
    }

    static Selection choose(java.awt.Component parent, Routine routine, int selectedIndex)
    {
        if (routine.steps.isEmpty())
        {
            return null;
        }
        String[] labels = new String[routine.steps.size()];
        for (int index = 0; index < labels.length; index++)
        {
            labels[index] = (index + 1) + ". " + routine.steps.get(index).describe();
        }
        JList<String> steps = new JList<>(labels);
        steps.setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        int initialIndex = Math.max(0, Math.min(selectedIndex, labels.length - 1));
        steps.setSelectedIndex(initialIndex);
        steps.ensureIndexIsVisible(initialIndex);
        JSpinner iterations = new JSpinner(new SpinnerNumberModel(0, 0, 9999, 1));
        JPanel footer = new JPanel(new BorderLayout(5, 5));
        footer.add(new JLabel("Total passes (0 = indefinitely)"), BorderLayout.WEST);
        footer.add(iterations, BorderLayout.EAST);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(new JLabel("Select a range by dragging or Shift-clicking."), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(steps);
        scroll.setPreferredSize(new Dimension(350, 230));
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        if (JOptionPane.showConfirmDialog(parent, panel, "Loop steps",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION
            || steps.isSelectionEmpty())
        {
            return null;
        }
        return new Selection(steps.getMinSelectionIndex(), steps.getMaxSelectionIndex(), (Integer) iterations.getValue());
    }
}
