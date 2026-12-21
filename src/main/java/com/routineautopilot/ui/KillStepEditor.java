package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.interaction.KillTargetMatcher;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

class KillStepEditor
{
    static void open(Component parent, RoutineAutopilotPlugin plugin, RoutineStep existing,
        Consumer<RoutineStep> onSave)
    {
        RoutineStep draft = new RoutineStep();
        draft.type = StepType.KILL_NPCS;
        if (existing != null)
        {
            draft.customName = existing.customName;
            draft.requiresManualResolution = existing.type == StepType.KILL_NPCS && existing.requiresManualResolution;
            draft.targetId = existing.targetId;
            draft.target = KillTargetMatcher.displayName(existing.target);
            draft.requiredKills = Math.max(1, Math.min(10000, existing.requiredKills));
            draft.useSlayerRemaining = existing.useSlayerRemaining;
        }
        showEditor(parent, plugin, draft, onSave);
    }

    private static void showEditor(Component parent, RoutineAutopilotPlugin plugin, RoutineStep draft,
        Consumer<RoutineStep> onSave)
    {
        JSpinner count = new JSpinner(new SpinnerNumberModel(draft.requiredKills, 1, 10000, 1));
        JCheckBox useSlayerRemaining = new JCheckBox("Use remaining Slayer task count", draft.useSlayerRemaining);
        count.setEnabled(!draft.useSlayerRemaining);
        useSlayerRemaining.addActionListener(event -> count.setEnabled(!useSlayerRemaining.isSelected()));

        javax.swing.JTextField name = new javax.swing.JTextField(draft.customName == null ? "" : draft.customName);
        JCheckBox manualResolution = new JCheckBox("", draft.requiresManualResolution);
        JPanel fields = new JPanel(new GridLayout(0, 2, 5, 5));
        fields.add(new JLabel("Step name (optional)"));
        fields.add(name);
        fields.add(new JLabel("NPC"));
        fields.add(new JLabel(draft.targetId > 0 ? draft.target : "None selected"));
        fields.add(new JLabel("NPC ID"));
        fields.add(new JLabel(draft.targetId > 0 ? String.valueOf(draft.targetId) : "—"));
        fields.add(new JLabel("Kill count"));
        fields.add(count);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(fields, BorderLayout.CENTER);
        JPanel choices = new JPanel();
        choices.setLayout(new javax.swing.BoxLayout(choices, javax.swing.BoxLayout.Y_AXIS));
        JPanel manualConfirmation = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        manualConfirmation.add(new JLabel("Manual Confirmation Required:"));
        manualConfirmation.add(manualResolution);
        choices.add(manualConfirmation);
        choices.add(useSlayerRemaining);
        panel.add(choices, BorderLayout.SOUTH);

        String[] options = {"Select NPC", "Save", "Cancel"};
        int result = JOptionPane.showOptionDialog(parent, panel, "Kill NPC step",
            JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[1]);
        draft.customName = name.getText().trim();
        draft.requiresManualResolution = manualResolution.isSelected();
        draft.requiredKills = (Integer) count.getValue();
        draft.useSlayerRemaining = useSlayerRemaining.isSelected();
        if (result == 0)
        {
            plugin.beginNpcSelection(selected ->
            {
                if (selected != null)
                {
                    draft.targetId = selected.id;
                    draft.target = selected.name;
                }
                showEditor(parent, plugin, draft, onSave);
            });
        }
        else if (result == 1)
        {
            if (draft.targetId <= 0)
            {
                JOptionPane.showMessageDialog(parent, "Select an NPC first.");
                showEditor(parent, plugin, draft, onSave);
                return;
            }
            onSave.accept(draft);
        }
    }
}
