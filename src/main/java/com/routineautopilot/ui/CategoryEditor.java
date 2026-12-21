package com.routineautopilot.ui;

import com.routineautopilot.model.RoutineCategory;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JButton;
import net.runelite.client.game.ItemManager;

class CategoryEditor
{
    private static final SidebarIcon.Symbol[] ICONS = {
        SidebarIcon.Symbol.FOLDER, SidebarIcon.Symbol.FOOTSTEPS, SidebarIcon.Symbol.NPC,
        SidebarIcon.Symbol.OBJECT, SidebarIcon.Symbol.INVENTORY, SidebarIcon.Symbol.TELEPORT,
        SidebarIcon.Symbol.CURSOR, SidebarIcon.Symbol.STAR, SidebarIcon.Symbol.RECORD
    };

    static boolean edit(Component parent, RoutineCategory category, ItemManager itemManager)
    {
        JTextField name = new JTextField(category.name == null ? "" : category.name, 18);
        JPanel fields = new JPanel(new BorderLayout(5, 8));
        JPanel nameField = new JPanel(new BorderLayout(0, 3));
        nameField.add(new JLabel("Category name (optional)"), BorderLayout.NORTH);
        nameField.add(name, BorderLayout.CENTER);
        fields.add(nameField, BorderLayout.NORTH);
        JPanel icons = new JPanel(new GridLayout(0, 5, 4, 4));
        ButtonGroup selection = new ButtonGroup();
        SidebarIcon.Symbol[] selectedIcon = {category.icon == null ? null : category.iconSymbol()};
        int[] selectedItem = {category.itemIconId};
        JToggleButton noIcon = new JToggleButton("None");
        noIcon.setSelected(selectedIcon[0] == null && selectedItem[0] <= 0);
        noIcon.addActionListener(event ->
        {
            selectedIcon[0] = null;
            selectedItem[0] = -1;
        });
        selection.add(noIcon);
        icons.add(noIcon);
        JButton chooseItem = new JButton(selectedItem[0] > 0 ? "Change item icon" : "Choose item icon");
        for (SidebarIcon.Symbol symbol : ICONS)
        {
            JToggleButton button = new JToggleButton(new SidebarIcon(symbol, new Color(240, 190, 80)));
            button.setToolTipText(symbol.name().toLowerCase(java.util.Locale.ROOT));
            button.setSelected(selectedItem[0] <= 0 && symbol == selectedIcon[0]);
            button.addActionListener(event ->
            {
                selectedIcon[0] = symbol;
                selectedItem[0] = -1;
                chooseItem.setText("Choose item icon");
            });
            selection.add(button);
            icons.add(button);
        }
        JPanel iconField = new JPanel(new BorderLayout(0, 3));
        iconField.add(new JLabel("Category icon"), BorderLayout.NORTH);
        iconField.add(icons, BorderLayout.CENTER);
        chooseItem.addActionListener(event ->
        {
            int itemId = ItemIconPicker.choose(parent, itemManager);
            if (itemId > 0)
            {
                selectedItem[0] = itemId;
                selection.clearSelection();
                chooseItem.setText("Item icon selected");
            }
        });
        iconField.add(chooseItem, BorderLayout.SOUTH);
        fields.add(iconField, BorderLayout.CENTER);
        while (true)
        {
            int result = JOptionPane.showConfirmDialog(parent, fields,
                category.id == null ? "New category" : "Edit category", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION)
            {
                return false;
            }
            if (!name.getText().trim().isEmpty() || selectedIcon[0] != null || selectedItem[0] > 0)
            {
                break;
            }
            JOptionPane.showMessageDialog(parent, "Choose an icon or enter a category name.");
        }
        category.name = name.getText().trim();
        category.icon = selectedIcon[0] == null ? null : selectedIcon[0].name();
        category.itemIconId = selectedItem[0];
        return true;
    }
}
