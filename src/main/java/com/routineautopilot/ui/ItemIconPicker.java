package com.routineautopilot.ui;

import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import net.runelite.client.game.ItemManager;
import net.runelite.http.api.item.ItemPrice;

class ItemIconPicker
{
    static int choose(java.awt.Component parent, ItemManager itemManager)
    {
        JTextField search = new JTextField(18);
        JButton searchButton = new JButton("Search");
        JPanel searchRow = new JPanel(new BorderLayout(4, 0));
        searchRow.add(search, BorderLayout.CENTER);
        searchRow.add(searchButton, BorderLayout.EAST);
        DefaultListModel<ItemPrice> results = new DefaultListModel<>();
        JList<ItemPrice> list = new JList<>(results);
        list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer((items, item, index, isSelected, hasFocus) ->
        {
            JLabel label = new JLabel(item.getName());
            label.setOpaque(true);
            label.setBackground(isSelected ? items.getSelectionBackground() : items.getBackground());
            label.setForeground(isSelected ? items.getSelectionForeground() : items.getForeground());
            return label;
        });
        JLabel preview = new JLabel("Select an item");
        Runnable findItems = () ->
        {
            String query = search.getText().trim();
            results.clear();
            if (query.length() < 2)
            {
                preview.setText("Enter at least two characters");
                return;
            }
            List<ItemPrice> matches = itemManager.search(query).stream()
                .sorted(Comparator.comparing(ItemPrice::getName, String.CASE_INSENSITIVE_ORDER))
                .limit(100).collect(Collectors.toList());
            matches.forEach(results::addElement);
            preview.setIcon(null);
            preview.setText(matches.size() + " results");
        };
        searchButton.addActionListener(event -> findItems.run());
        search.addActionListener(event -> findItems.run());
        list.addListSelectionListener(event ->
        {
            ItemPrice selected = list.getSelectedValue();
            if (!event.getValueIsAdjusting() && selected != null)
            {
                preview.setText(selected.getName());
                net.runelite.client.util.AsyncBufferedImage image = itemManager.getImage(selected.getId());
                if (image != null)
                {
                    image.addTo(preview);
                }
            }
        });
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.add(searchRow, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new java.awt.Dimension(300, 200));
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(preview, BorderLayout.SOUTH);
        int result = JOptionPane.showConfirmDialog(parent, panel, "Choose item icon",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION && list.getSelectedValue() != null ? list.getSelectedValue().getId() : -1;
    }
}
