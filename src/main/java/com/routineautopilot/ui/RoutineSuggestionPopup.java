package com.routineautopilot.ui;

import com.routineautopilot.model.Routine;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Window;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

public class RoutineSuggestionPopup
{
    private static final Color BACKGROUND = new Color(43, 42, 39);
    private static final Color TEXT = new Color(231, 224, 207);
    private static final Color GOLD = new Color(240, 190, 80);

    public static JDialog show(Component parent, List<Routine> routines, Consumer<Routine> onStart,
        Consumer<Routine> onSilence)
    {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Routine suggestions", Dialog.ModalityType.MODELESS);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JLabel title = new JLabel("Matching routines");
        title.setForeground(GOLD);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 18f));
        content.add(title, BorderLayout.NORTH);

        javax.swing.DefaultListModel<Routine> model = new javax.swing.DefaultListModel<>();
        routines.forEach(model::addElement);
        JList<Routine> choices = new JList<>(model);
        choices.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        choices.setBackground(BACKGROUND);
        choices.setForeground(TEXT);
        choices.setSelectionBackground(GOLD);
        choices.setSelectionForeground(Color.BLACK);
        choices.setCellRenderer((list, routine, index, selected, focused) ->
            new DefaultListCellRenderer().getListCellRendererComponent(
                list, routine.name, index, selected, focused));
        choices.setSelectedIndex(0);
        JScrollPane scroll = new JScrollPane(choices);
        scroll.setPreferredSize(new java.awt.Dimension(240, Math.min(180, Math.max(52, routines.size() * 24))));
        content.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));
        actions.setOpaque(false);
        JButton dismiss = new JButton("Dismiss");
        dismiss.addActionListener(event -> dialog.dispose());
        JButton silence = new JButton("Never suggest");
        silence.setToolTipText("Silence suggestions for the selected routine until re-enabled");
        silence.addActionListener(event ->
        {
            Routine selected = choices.getSelectedValue();
            if (selected == null)
            {
                return;
            }
            onSilence.accept(selected);
            model.removeElement(selected);
            if (model.isEmpty())
            {
                dialog.dispose();
                return;
            }
            choices.setSelectedIndex(0);
        });
        JButton start = new JButton("Start selected");
        start.addActionListener(event ->
        {
            Routine selected = choices.getSelectedValue();
            if (selected != null)
            {
                dialog.dispose();
                onStart.accept(selected);
            }
        });
        actions.add(silence);
        actions.add(dismiss);
        actions.add(start);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return dialog;
    }
}
