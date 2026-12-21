package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.activities.ActivityAssignments;
import com.routineautopilot.activities.ActivityType;
import com.routineautopilot.model.Routine;
import com.routineautopilot.sharing.RoutineTags;
import java.awt.Component;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
        JButton detected = new JButton("Add detected rumours and bounties");
        detected.setToolTipText("Check your quetzal whistle or accept a Sailing bounty first");
        detected.addActionListener(event -> plugin.readObservedActivities((type, target) ->
        {
            JTextField field = type == ActivityType.HUNTER_RUMOUR ? hunter : bounty;
            field.setText(joinWith(field.getText(), target));
        }));
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(new JLabel("<html><b>Suggest this routine for specific assignments</b><br>"
            + "Enter assignment names separated by commas. Leave unused fields blank.</html>"));
        panel.add(Box.createVerticalStrut(10));
        addActivityField(panel, "Slayer tasks", "e.g. Hellhounds", slayer);
        panel.add(currentSlayer);
        panel.add(Box.createVerticalStrut(10));
        addActivityField(panel, "Hunter rumours", "e.g. Herbiboar", hunter);
        panel.add(Box.createVerticalStrut(10));
        addActivityField(panel, "Sailing bounties", "Enter bounty names", bounty);
        panel.add(Box.createVerticalStrut(5));
        panel.add(new JLabel("<html>Check your quetzal whistle or accept a bounty in-game<br>"
            + "before adding detected activities.</html>"));
        panel.add(detected);
        if (JOptionPane.showConfirmDialog(parent, panel, "Link assignments to routine",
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

    private static void addActivityField(JPanel panel, String title, String example, JTextField field)
    {
        JPanel heading = new JPanel(new BorderLayout());
        heading.add(new JLabel(title), BorderLayout.WEST);
        panel.add(heading);
        field.setToolTipText(example + " · Separate multiple names with commas");
        panel.add(field);
        panel.add(new JLabel(example));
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
