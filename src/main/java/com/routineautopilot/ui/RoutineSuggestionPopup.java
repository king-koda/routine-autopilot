package com.routineautopilot.ui;

import com.routineautopilot.model.Routine;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.JComponent;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

public class RoutineSuggestionPopup
{
    private static final Color BACKGROUND = new Color(43, 42, 39);
    private static final Color TEXT = new Color(231, 224, 207);
    private static final Color GOLD = new Color(240, 190, 80);
    private static final Color BUTTON = new Color(66, 61, 51);
    private static final Color SELECTED = new Color(37, 62, 62);
    private static final Color ACCENT = new Color(114, 211, 193);

    public static JDialog show(Component parent, List<Routine> routines, Consumer<Routine> onStart,
        Consumer<Routine> onSilence)
    {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Suggested routines", Dialog.ModalityType.MODELESS);
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        SidebarColumn heading = new SidebarColumn();
        heading.setOpaque(false);
        JLabel title = new JLabel("Start a suggested routine?", new SidebarIcon(SidebarIcon.Symbol.PLAY, GOLD), JLabel.LEFT);
        title.setForeground(TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        heading.add(title);
        JLabel subtitle = new JLabel(routines.size() == 1 ? "This routine matches your current activity."
            : "These routines match your current activity.");
        subtitle.setForeground(TEXT);
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        heading.add(subtitle);
        content.add(heading, BorderLayout.NORTH);

        javax.swing.DefaultListModel<Routine> model = new javax.swing.DefaultListModel<>();
        routines.forEach(model::addElement);
        JList<Routine> choices = new JList<>(model);
        choices.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        choices.setBackground(BACKGROUND);
        choices.setForeground(TEXT);
        choices.setFixedCellHeight(40);
        choices.setCellRenderer((list, routine, index, selected, focused) ->
        {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setBackground(selected ? SELECTED : BACKGROUND);
            row.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            JLabel name = new JLabel(routine.name, new SidebarIcon(SidebarIcon.Symbol.SUBROUTINE,
                selected ? ACCENT : GOLD), JLabel.LEFT);
            name.setForeground(TEXT);
            name.setFont(name.getFont().deriveFont(Font.BOLD, 16f));
            row.add(name, BorderLayout.CENTER);
            return row;
        });
        if (!model.isEmpty())
        {
            choices.setSelectedIndex(0);
        }
        JScrollPane scroll = new JScrollPane(choices);
        scroll.setBorder(BorderFactory.createLineBorder(BUTTON, 1, true));
        scroll.setPreferredSize(new Dimension(330, Math.min(200, Math.max(42, routines.size() * 40 + 2))));
        content.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        SidebarButton dismiss = new SidebarButton("Not now", null, BUTTON, TEXT);
        dismiss.addActionListener(event -> dialog.dispose());
        SidebarButton silence = new SidebarButton("Don't suggest this routine", null, BACKGROUND, TEXT);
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
        SidebarButton start = new SidebarButton("Start routine", SidebarIcon.Symbol.PLAY, GOLD, Color.BLACK);
        Runnable startSelected = () ->
        {
            Routine selected = choices.getSelectedValue();
            if (selected != null)
            {
                dialog.dispose();
                onStart.accept(selected);
            }
        };
        start.addActionListener(event -> startSelected.run());
        choices.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseClicked(MouseEvent event)
            {
                if (event.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(event))
                {
                    startSelected.run();
                }
            }
        });
        actions.add(dismiss);
        actions.add(start);
        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setOpaque(false);
        footer.add(actions, BorderLayout.NORTH);
        footer.add(silence, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(start);
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return dialog;
    }
}
