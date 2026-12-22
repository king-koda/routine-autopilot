package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

class RoutineEditor
{
    static void open(RoutineAutopilotPlugin plugin, Routine routine)
    {
        DefaultListModel<String> steps = new DefaultListModel<>();
        refreshSteps(steps, routine);
        JList<String> list = new JList<>(steps);
        list.setSelectedIndex(0);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(380, 320));
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(scroll, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(buttons, BorderLayout.SOUTH);

        JButton edit = new JButton("Edit selected step");
        JButton delete = new JButton("Delete selected step");
        JButton guide = new JButton("Guide from selected step");
        JButton record = new JButton("Re-record from selected step");
        buttons.add(edit);
        buttons.add(delete);
        buttons.add(guide);
        buttons.add(record);

        edit.addActionListener(event ->
        {
            int index = list.getSelectedIndex();
            if (index < 0)
            {
                return;
            }
            editStep(routine.steps.get(index), () ->
            {
                plugin.saveEditedRoutine(routine);
                refreshSteps(steps, routine);
                list.setSelectedIndex(index);
            });
        });
        delete.addActionListener(event ->
        {
            int index = list.getSelectedIndex();
            if (index < 0 || JOptionPane.showConfirmDialog(panel, "Delete this step?", "Delete step",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            {
                return;
            }
            routine.steps.remove(index);
            plugin.saveEditedRoutine(routine);
            refreshSteps(steps, routine);
            list.setSelectedIndex(Math.min(index, routine.steps.size() - 1));
        });
        guide.addActionListener(event ->
        {
            int index = list.getSelectedIndex();
            if (index >= 0)
            {
                closeDialog(panel);
                plugin.startGuideFrom(routine, index);
            }
        });
        record.addActionListener(event ->
        {
            int index = list.getSelectedIndex();
            if (index >= 0)
            {
                closeDialog(panel);
                plugin.recordFrom(routine, index);
            }
        });
        JOptionPane.showMessageDialog(null, panel, "Edit " + routine.name, JOptionPane.PLAIN_MESSAGE);
    }

    private static void closeDialog(JPanel panel)
    {
        java.awt.Window window = javax.swing.SwingUtilities.getWindowAncestor(panel);
        if (window != null)
        {
            window.dispose();
        }
    }

    private static void refreshSteps(DefaultListModel<String> model, Routine routine)
    {
        model.clear();
        for (int index = 0; index < routine.steps.size(); index++)
        {
            RoutineStep step = routine.steps.get(index);
            String location = step.location == null ? "" : " (" + step.location.x + ", "
                + step.location.y + ", " + step.location.plane + ")";
            model.addElement((index + 1) + ". " + step.describe() + location);
        }
    }

    static void editStep(RoutineStep step, Runnable onSave)
    {
        JTextField name = new JTextField(step.customName == null ? "" : step.customName);
        javax.swing.JCheckBox manualResolution = new javax.swing.JCheckBox("", step.requiresManualResolution);
        javax.swing.JCheckBox exactTileClick = new javax.swing.JCheckBox("", step.strictWalkClicks);
        JPanel fields = new JPanel(new GridLayout(0, 2, 5, 5));
        fields.add(new javax.swing.JLabel("Change Step Name:"));
        fields.add(name);
        javax.swing.JSpinner waitSeconds = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(
            Math.max(1, Math.min(3600, step.waitSeconds)), 1, 3600, 1));
        if (step.type == StepType.WAIT_SECONDS)
        {
            fields.add(new javax.swing.JLabel("Wait seconds:"));
            fields.add(waitSeconds);
        }
        javax.swing.JSpinner targetWorld = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(
            Math.max(0, Math.min(9999, step.targetWorld)), 0, 9999, 1));
        if (step.type == StepType.WORLD_HOP)
        {
            fields.add(new javax.swing.JLabel("Target world (0 = any other):"));
            fields.add(targetWorld);
        }
        javax.swing.JSpinner skipCount = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(
            Math.max(1, Math.min(5000, step.skipWhenFalse)), 1, 5000, 1));
        if (step.type == StepType.BRANCH_CONDITION)
        {
            fields.add(new javax.swing.JLabel("Steps to skip if false:"));
            fields.add(skipCount);
        }
        javax.swing.JSpinner loopBack = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(
            Math.max(1, Math.min(5000, step.loopBackSteps)), 1, 5000, 1));
        javax.swing.JSpinner loopIterations = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(
            Math.max(0, Math.min(9999, step.loopIterations)), 0, 9999, 1));
        if (step.type == StepType.LOOP)
        {
            fields.add(new javax.swing.JLabel("Previous steps to loop:"));
            fields.add(loopBack);
            fields.add(new javax.swing.JLabel("Total passes (0 = indefinitely):"));
            fields.add(loopIterations);
        }
        if (step.type != StepType.IF_CONDITION && step.type != StepType.END_IF)
        {
            fields.add(new javax.swing.JLabel("Manual Confirmation Required:"));
            fields.add(manualResolution);
        }
        if (step.type == StepType.WALK)
        {
            fields.add(new javax.swing.JLabel("Exact Tile Click Required:"));
            fields.add(exactTileClick);
        }
        if (JOptionPane.showConfirmDialog(null, fields, "Edit step", JOptionPane.OK_CANCEL_OPTION)
            != JOptionPane.OK_OPTION)
        {
            return;
        }
        if (step.type == StepType.WAIT_SECONDS)
        {
            step.waitSeconds = (Integer) waitSeconds.getValue();
        }
        if (step.type == StepType.WORLD_HOP)
        {
            step.targetWorld = (Integer) targetWorld.getValue();
        }
        if (step.type == StepType.BRANCH_CONDITION)
        {
            step.skipWhenFalse = (Integer) skipCount.getValue();
        }
        if (step.type == StepType.LOOP)
        {
            step.loopBackSteps = (Integer) loopBack.getValue();
            step.loopIterations = (Integer) loopIterations.getValue();
        }
        step.customName = name.getText().trim();
        step.requiresManualResolution = manualResolution.isSelected();
        if (step.type == StepType.WALK)
        {
            step.strictWalkClicks = exactTileClick.isSelected();
        }
        onSave.run();
    }
}
