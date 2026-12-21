package com.routineautopilot.slayer;

import com.routineautopilot.model.Routine;

import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.function.Consumer;

public class SlayerRoutinePrompt
{
    public static JDialog show(Component parent, SlayerAssignments.Assignment assignment, List<Routine> routines,
        Consumer<Routine> onStart)
    {
        JComboBox<Routine> selection = new JComboBox<>(routines.toArray(new Routine[0]));
        selection.setRenderer((list, routine, index, isSelected, hasFocus) ->
            new javax.swing.DefaultListCellRenderer().getListCellRendererComponent(
                list, routine == null ? "" : routine.name, index, isSelected, hasFocus));
        JPanel content = new JPanel(new BorderLayout(0, 6));
        content.add(new JLabel(assignment.remaining + " " + assignment.name), BorderLayout.NORTH);
        content.add(selection, BorderLayout.CENTER);
        JOptionPane prompt = new JOptionPane(content, JOptionPane.INFORMATION_MESSAGE,
            JOptionPane.OK_CANCEL_OPTION, null, new String[]{"Start routine", "Dismiss"}, "Start routine");
        JDialog dialog = prompt.createDialog(parent, "Slayer routine suggestion");
        dialog.setModal(false);
        prompt.addPropertyChangeListener(event ->
        {
            if (!JOptionPane.VALUE_PROPERTY.equals(event.getPropertyName())
                || event.getNewValue() == JOptionPane.UNINITIALIZED_VALUE)
            {
                return;
            }
            if ("Start routine".equals(event.getNewValue()) && selection.getSelectedItem() instanceof Routine)
            {
                onStart.accept((Routine) selection.getSelectedItem());
            }
            dialog.dispose();
        });
        dialog.setVisible(true);
        return dialog;
    }
}
