package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCategory;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

class SubroutinePicker extends SidebarColumn
{
    private static final Color GOLD = new Color(240, 190, 80);
    private static final Color TEXT = new Color(231, 224, 207);
    private static final Color BUTTON = new Color(66, 61, 51);
    private static final Color BORDER = new Color(79, 70, 53);

    private static class CategoryOption
    {
        final String id;
        final String name;
        final RoutineCategory category;

        CategoryOption(String id, String name)
        {
            this(id, name, null);
        }

        CategoryOption(String id, String name, RoutineCategory category)
        {
            this.id = id;
            this.name = name;
            this.category = category;
        }

        @Override
        public String toString()
        {
            return name;
        }
    }

    SubroutinePicker(RoutineAutopilotPlugin plugin, Routine destination, BiConsumer<Routine, Boolean> onInsert, Runnable onCancel)
    {
        List<Routine> subroutines = plugin.getRoutines().stream()
            .filter(routine -> routine.isSubroutine && !Objects.equals(routine.id, destination.id))
            .collect(Collectors.toList());
        setOpaque(false);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(7, 7, 7, 7)));
        JLabel title = new JLabel("Insert Subroutine");
        title.setIcon(new SidebarIcon(SidebarIcon.Symbol.SUBROUTINE, GOLD));
        title.setForeground(GOLD);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        add(title);
        JComboBox<CategoryOption> categories = new JComboBox<>();
        categories.addItem(new CategoryOption("*", "All Categories"));
        categories.addItem(new CategoryOption(null, "Uncategorised"));
        for (RoutineCategory category : plugin.getCategories())
        {
            if (category.isAvailableFor(true))
            {
                categories.addItem(new CategoryOption(category.id, category.hasName() ? category.name : "", category));
            }
        }
        categories.setRenderer((items, option, index, isSelected, hasFocus) ->
        {
            JLabel label = (JLabel) new DefaultListCellRenderer().getListCellRendererComponent(items,
                option == null ? "" : option.name, index, isSelected, hasFocus);
            if (option != null && option.category != null)
            {
                RoutineCategory category = option.category;
                if (category.itemIconId > 0)
                {
                    net.runelite.client.util.AsyncBufferedImage image = plugin.getItemManager().getImage(category.itemIconId);
                    if (image != null)
                    {
                        image.addTo(label);
                    }
                }
                else if (category.selectedIcon() != null)
                {
                    label.setIcon(new SidebarIcon(category.selectedIcon(), GOLD));
                }
            }
            return label;
        });
        categories.setBackground(BUTTON);
        categories.setForeground(TEXT);
        JTextField search = new JTextField();
        search.setBackground(new Color(34, 33, 30));
        search.setForeground(TEXT);
        search.setCaretColor(GOLD);
        JLabel categoryLabel = new JLabel("Category");
        categoryLabel.setForeground(TEXT);
        add(categoryLabel);
        add(categories);
        JLabel searchLabel = new JLabel("Search Name");
        searchLabel.setForeground(TEXT);
        add(searchLabel);
        add(search);
        DefaultListModel<Routine> model = new DefaultListModel<>();
        JList<Routine> list = new JList<>(model);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(new Color(43, 42, 39));
        list.setForeground(TEXT);
        list.setSelectionBackground(GOLD);
        list.setSelectionForeground(Color.BLACK);
        list.setCellRenderer((items, routine, index, isSelected, hasFocus) ->
        {
            JLabel label = (JLabel) new DefaultListCellRenderer().getListCellRendererComponent(items,
                routine.name + " · " + routine.steps.size() + " steps", index, isSelected, hasFocus);
            label.setIcon(new SidebarIcon(SidebarIcon.Symbol.SUBROUTINE, isSelected ? Color.BLACK : GOLD));
            label.setBorder(BorderFactory.createEmptyBorder(5, 4, 5, 4));
            return label;
        });
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(180, 150));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        add(scroll);
        JLabel status = new JLabel();
        status.setForeground(TEXT);
        add(status);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        actions.setOpaque(false);
        SidebarButton insert = new SidebarButton("Link Subroutine", SidebarIcon.Symbol.SUBROUTINE, BUTTON, GOLD);
        insert.addActionListener(event ->
        {
            if (list.getSelectedValue() != null)
            {
                onInsert.accept(list.getSelectedValue(), true);
            }
        });
        SidebarButton copy = new SidebarButton("Copy Steps", SidebarIcon.Symbol.SUBROUTINE, BUTTON, TEXT);
        copy.setToolTipText("Insert independent steps that will not change with the source");
        insert.setToolTipText("Link to this subroutine so future changes apply");
        copy.addActionListener(event ->
        {
            if (list.getSelectedValue() != null)
            {
                onInsert.accept(list.getSelectedValue(), false);
            }
        });
        SidebarButton cancel = new SidebarButton("Cancel", null, BUTTON, TEXT);
        cancel.addActionListener(event -> onCancel.run());
        actions.add(insert);
        actions.add(copy);
        actions.add(cancel);
        add(actions);
        Runnable refresh = () ->
        {
            CategoryOption category = (CategoryOption) categories.getSelectedItem();
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            model.clear();
            for (Routine routine : RoutineCollections.recorded(subroutines))
            {
                boolean matchesCategory = category == null || "*".equals(category.id)
                    || Objects.equals(category.id, routine.categoryId);
                boolean matchesName = routine.name.toLowerCase(Locale.ROOT).contains(query);
                if (matchesCategory && matchesName)
                {
                    model.addElement(routine);
                }
            }
            if (!model.isEmpty())
            {
                list.setSelectedIndex(0);
            }
            insert.setEnabled(!model.isEmpty());
            copy.setEnabled(!model.isEmpty());
            status.setText(model.isEmpty() ? "No matching subroutines" : "");
        };
        categories.addActionListener(event -> refresh.run());
        search.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent event) { refresh.run(); }
            public void removeUpdate(DocumentEvent event) { refresh.run(); }
            public void changedUpdate(DocumentEvent event) { refresh.run(); }
        });
        refresh.run();
    }
}
