package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.activities.ActivityAssignments;
import com.routineautopilot.activities.ActivityType;
import com.routineautopilot.model.Routine;
import com.routineautopilot.sharing.RoutineTags;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.ArrayList;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

class RoutineActivityEditor
{
    static boolean edit(Component parent, RoutineAutopilotPlugin plugin, Routine routine)
    {
        JTextField slayer = new JTextField(join(routine.slayerTasks), 22);
        JTextField hunter = new JTextField(join(routine.hunterRumours), 22);
        JTextField bounty = new JTextField(join(routine.bountyTasks), 22);
        JPanel fields = new JPanel(new GridLayout(0, 2, 5, 5));
        fields.add(new JLabel("Slayer tasks:"));
        fields.add(slayer);
        fields.add(new JLabel("Hunter rumours:"));
        fields.add(hunter);
        fields.add(new JLabel("Sailing bounties:"));
        fields.add(bounty);
        JButton currentSlayer = new JButton("Use current Slayer task");
        currentSlayer.addActionListener(event -> plugin.readCurrentSlayerTask(task ->
        {
            if (task != null)
            {
                slayer.setText(joinWith(slayer.getText(), task));
            }
            else
            {
                JOptionPane.showMessageDialog(parent, "No active Slayer task found.");
            }
        }));
        JButton detected = new JButton("Add detected activities");
        detected.setToolTipText("Check your quetzal whistle or accept a Sailing bounty first");
        detected.addActionListener(event -> plugin.readObservedActivities((type, target) ->
        {
            JTextField field = type == ActivityType.HUNTER_RUMOUR ? hunter : bounty;
            field.setText(joinWith(field.getText(), target));
        }));
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        buttons.add(currentSlayer);
        buttons.add(detected);
        JPanel panel = new JPanel(new java.awt.BorderLayout(0, 5));
        panel.add(fields, java.awt.BorderLayout.CENTER);
        panel.add(buttons, java.awt.BorderLayout.SOUTH);
        if (JOptionPane.showConfirmDialog(parent, panel, "Linked activities",
            JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
        {
            return false;
        }
        routine.slayerTasks = RoutineTags.parse(slayer.getText());
        if (!routine.slayerTasks.isEmpty())
        {
            routine.tags = RoutineTags.parse(join(routine.tags) + ",slayer");
        }
        ActivityAssignments.setTargets(routine, ActivityType.HUNTER_RUMOUR, RoutineTags.parse(hunter.getText()));
        ActivityAssignments.setTargets(routine, ActivityType.SAILING_BOUNTY, RoutineTags.parse(bounty.getText()));
        return true;
    }

    private static String join(java.util.List<String> values)
    {
        return String.join(", ", values == null ? new ArrayList<>() : values);
    }

    private static String joinWith(String existing, String value)
    {
        return String.join(", ", RoutineTags.parse(existing + "," + value));
    }
}
