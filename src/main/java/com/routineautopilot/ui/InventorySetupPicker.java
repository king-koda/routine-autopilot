package com.routineautopilot.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class InventorySetupPicker
{
    public static String choose(Component parent, List<String> names, Map<String, String> categories)
    {
        JComboBox<String> categoryFilter = new JComboBox<>();
        categoryFilter.addItem("All categories");
        categoryFilter.addItem("Uncategorised");
        for (String category : new TreeSet<>(categories.values()))
        {
            categoryFilter.addItem(category);
        }
        JTextField search = new JTextField();
        DefaultListModel<String> model = new DefaultListModel<>();
        JList<String> setups = new JList<>(model);
        setups.setCellRenderer((list, name, index, isSelected, hasFocus) ->
            new javax.swing.DefaultListCellRenderer().getListCellRendererComponent(list,
                name + " · " + categories.getOrDefault(name, "Uncategorised"), index, isSelected, hasFocus));
        Runnable refresh = () ->
        {
            String category = (String) categoryFilter.getSelectedItem();
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            model.clear();
            for (String name : names)
            {
                String setupCategory = categories.getOrDefault(name, "Uncategorised");
                if (("All categories".equals(category) || setupCategory.equals(category))
                    && (name.toLowerCase(Locale.ROOT).contains(query)
                        || setupCategory.toLowerCase(Locale.ROOT).contains(query)))
                {
                    model.addElement(name);
                }
            }
            if (!model.isEmpty())
            {
                setups.setSelectedIndex(0);
            }
        };
        categoryFilter.addActionListener(event -> refresh.run());
        search.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent event) { refresh.run(); }
            public void removeUpdate(DocumentEvent event) { refresh.run(); }
            public void changedUpdate(DocumentEvent event) { refresh.run(); }
        });
        refresh.run();
        JPanel filters = new JPanel(new java.awt.GridLayout(0, 1, 2, 4));
        filters.add(new JLabel("Category"));
        filters.add(categoryFilter);
        filters.add(new JLabel("Search setups"));
        filters.add(search);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(filters, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(setups);
        scroll.setPreferredSize(new Dimension(360, 220));
        panel.add(scroll, BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(parent, panel, "Load inventory setup",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION ? setups.getSelectedValue() : null;
    }
}
