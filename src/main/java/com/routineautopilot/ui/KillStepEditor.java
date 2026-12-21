package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.interaction.KillTargetMatcher;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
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
        JCheckBox useSlayerRemaining = new JCheckBox("", draft.useSlayerRemaining);
        count.setEnabled(!draft.useSlayerRemaining);
        useSlayerRemaining.addActionListener(event -> count.setEnabled(!useSlayerRemaining.isSelected()));

        javax.swing.JTextField name = new javax.swing.JTextField(draft.customName == null ? "" : draft.customName);
        JCheckBox manualResolution = new JCheckBox("", draft.requiresManualResolution);
        JPanel fields = new JPanel(new GridLayout(0, 2, 5, 5));
        fields.add(new JLabel("Step name (optional)"));
        fields.add(name);
        SidebarButton selectNpc = new SidebarButton("Select NPC", SidebarIcon.Symbol.NPC,
            new Color(38, 66, 49), new Color(145, 218, 159));
        selectNpc.setToolTipText(draft.targetId > 0 ? "Selected: " + draft.target : "Select the NPC in the game");
        fields.add(new JLabel("NPC"));
        fields.add(selectNpc);
        fields.add(new JLabel("NPC ID"));
        fields.add(new JLabel(draft.targetId > 0 ? String.valueOf(draft.targetId) : "—"));
        fields.add(new JLabel("Kill count"));
        fields.add(count);
        fields.add(new JLabel("Manual Confirmation Required:"));
        fields.add(manualResolution);
        fields.add(new JLabel("Use remaining Slayer task count:"));
        fields.add(useSlayerRemaining);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(fields, BorderLayout.CENTER);

        String selectNpcAction = "Select NPC";
        JOptionPane options = new JOptionPane(panel, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION,
            null, new Object[]{"Save", "Cancel"}, "Save");
        JDialog dialog = options.createDialog(parent, "Kill NPC step");
        selectNpc.addActionListener(event -> options.setValue(selectNpcAction));
        dialog.setVisible(true);
        dialog.dispose();
        Object result = options.getValue();
        draft.customName = name.getText().trim();
        draft.requiresManualResolution = manualResolution.isSelected();
        draft.requiredKills = (Integer) count.getValue();
        draft.useSlayerRemaining = useSlayerRemaining.isSelected();
        if (selectNpcAction.equals(result))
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
        else if ("Save".equals(result))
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
