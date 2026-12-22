package com.routineautopilot.sharing;

import com.routineautopilot.model.Routine;

import java.awt.Component;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JList;
import javax.swing.JLabel;
import javax.swing.ListSelectionModel;
import java.awt.datatransfer.StringSelection;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class RoutineShareDialog
{
    public static String promptImport(Component parent)
    {
        JTextArea text = createTextArea("");
        JPanel content = new JPanel(new java.awt.BorderLayout(0, 8));
        JLabel warning = new JLabel("<html><b>Warning</b><br>Large collections may temporarily slow the client during import.</html>");
        warning.setForeground(new java.awt.Color(240, 190, 80));
        content.add(warning, java.awt.BorderLayout.NORTH);
        content.add(new JScrollPane(text), java.awt.BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(parent, content, "Import routine or collection code",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION ? text.getText().trim() : null;
    }

    public static List<Routine> chooseRoutines(Component parent, List<Routine> routines)
    {
        if (routines.isEmpty())
        {
            return new ArrayList<>();
        }
        String[] names = routines.stream()
            .map(routine -> routine.name + (routine.isSubroutine ? " (Subroutine)" : " (Routine)"))
            .toArray(String[]::new);
        JList<String> selection = new JList<>(names);
        selection.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        selection.setSelectionInterval(0, names.length - 1);
        int result = JOptionPane.showConfirmDialog(parent, new JScrollPane(selection), "Select routines and subroutines to export",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        List<Routine> selected = new ArrayList<>();
        if (result != JOptionPane.OK_OPTION)
        {
            return selected;
        }
        for (int index : selection.getSelectedIndices())
        {
            selected.add(routines.get(index));
        }
        return selected;
    }

    public static void showExport(Component parent, String share)
    {
        JTextArea text = createTextArea(share);
        text.setEditable(false);
        text.selectAll();
        int result = JOptionPane.showOptionDialog(parent, new JScrollPane(text), "Export sharing code",
            JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, new String[]{"Copy", "Close"}, "Copy");
        if (result == 0)
        {
            try
            {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(share), null);
            }
            catch (IllegalStateException exception)
            {
                JOptionPane.showMessageDialog(parent, "Clipboard unavailable. Select and copy the code from the field.");
                showExport(parent, share);
            }
        }
    }

    private static JTextArea createTextArea(String text)
    {
        JTextArea field = new JTextArea(text, 8, 32);
        field.setLineWrap(true);
        field.setWrapStyleWord(false);
        return field;
    }
}
