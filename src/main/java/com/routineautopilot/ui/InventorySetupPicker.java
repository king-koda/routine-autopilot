package com.routineautopilot.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.AbstractListModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

class InventorySetupPicker extends SidebarColumn
{
    private static final Color TEXT = new Color(231, 224, 207);
    private static final Color GOLD = new Color(240, 190, 80);
    private static final Color BUTTON = new Color(66, 61, 51);
    private static final Color BORDER = new Color(79, 70, 53);
    private static final Color SELECTED = new Color(38, 66, 49);
    private static final String ALL_CATEGORIES = "All categories";
    private static final String UNCATEGORISED = "Uncategorised";
    private static final int SEARCH_DELAY_MS = 200;

    private static class SetupListModel extends AbstractListModel<String>
    {
        private List<String> names = List.of();

        @Override
        public int getSize() { return names.size(); }

        @Override
        public String getElementAt(int index) { return names.get(index); }

        void replace(List<String> updatedNames)
        {
            int previousSize = names.size();
            names = List.of();
            if (previousSize > 0)
            {
                fireIntervalRemoved(this, 0, previousSize - 1);
            }
            names = updatedNames;
            if (!names.isEmpty())
            {
                fireIntervalAdded(this, 0, names.size() - 1);
            }
        }
    }

    InventorySetupPicker(List<String> names, Map<String, String> categories, String selectedName,
        Consumer<String> onSelect, Runnable onCancel)
    {
        setOpaque(false);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0),
            BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(8, 8, 8, 8))));

        JLabel title = new JLabel("Choose inventory setup",
            new SidebarIcon(SidebarIcon.Symbol.INVENTORY, GOLD), JLabel.LEFT);
        title.setForeground(TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        add(title);

        JComboBox<String> categoryFilter = new JComboBox<>();
        categoryFilter.addItem(ALL_CATEGORIES);
        categoryFilter.addItem(UNCATEGORISED);
        for (String category : new TreeSet<>(categories.values()))
        {
            if (!UNCATEGORISED.equals(category))
            {
                categoryFilter.addItem(category);
            }
        }
        categoryFilter.setBackground(BUTTON);
        categoryFilter.setForeground(TEXT);
        addLabel("Category");
        add(categoryFilter);

        JTextField search = new JTextField();
        search.setBackground(new Color(34, 33, 30));
        search.setForeground(TEXT);
        search.setCaretColor(GOLD);
        addLabel("Search setups");
        add(search);

        List<String> sortedNames = new ArrayList<>(names);
        sortedNames.sort(String.CASE_INSENSITIVE_ORDER);
        Map<String, String> searchableNames = new java.util.HashMap<>();
        Map<String, String> searchableCategories = new java.util.HashMap<>();
        for (String name : sortedNames)
        {
            searchableNames.put(name, name.toLowerCase(Locale.ROOT));
            searchableCategories.put(name, categories.getOrDefault(name, UNCATEGORISED).toLowerCase(Locale.ROOT));
        }
        SetupListModel model = new SetupListModel();
        JList<String> setups = new JList<>(model);
        setups.setFixedCellHeight(30);
        setups.setFixedCellWidth(180);
        setups.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setups.setBackground(new Color(43, 42, 39));
        setups.setForeground(TEXT);
        setups.setSelectionBackground(SELECTED);
        setups.setSelectionForeground(TEXT);
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        setups.setCellRenderer((list, name, index, selected, focused) ->
        {
            JLabel label = (JLabel) renderer.getListCellRendererComponent(
                list, name + " · " + categories.getOrDefault(name, UNCATEGORISED), index, selected, focused);
            label.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
            label.setToolTipText(label.getText());
            return label;
        });
        JScrollPane scroll = new JScrollPane(setups);
        scroll.setPreferredSize(new Dimension(180, 145));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 145));
        add(scroll);

        JLabel status = new JLabel();
        status.setForeground(TEXT);
        add(status);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        actions.setOpaque(false);
        SidebarButton select = new SidebarButton("Use setup", SidebarIcon.Symbol.CHECK, BUTTON, GOLD);
        SidebarButton cancel = new SidebarButton("Cancel", null, BUTTON, TEXT);
        actions.add(select);
        actions.add(cancel);
        add(actions);

        Runnable refresh = () ->
        {
            String category = (String) categoryFilter.getSelectedItem();
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            String previousSelection = setups.getSelectedValue();
            List<String> matches = new ArrayList<>();
            List<String> otherMatches = new ArrayList<>();
            for (String name : sortedNames)
            {
                String setupCategory = categories.getOrDefault(name, UNCATEGORISED);
                boolean matchesCategory = ALL_CATEGORIES.equals(category) || setupCategory.equals(category);
                String searchableName = searchableNames.get(name);
                boolean matchesSearch = searchableName.contains(query) || searchableCategories.get(name).contains(query);
                if (matchesCategory && matchesSearch)
                {
                    (searchableName.startsWith(query) ? matches : otherMatches).add(name);
                }
            }
            matches.addAll(otherMatches);
            model.replace(matches);
            String preferred = previousSelection == null ? selectedName : previousSelection;
            if (preferred != null && matches.contains(preferred))
            {
                setups.setSelectedValue(preferred, true);
            }
            else if (model.getSize() > 0)
            {
                setups.setSelectedIndex(0);
            }
            select.setEnabled(model.getSize() > 0);
            status.setText(names.isEmpty() ? "Enable Inventory Setups and create a setup first."
                : model.getSize() == 0 ? "No matching setups" : " ");
        };
        Timer searchDelay = new Timer(SEARCH_DELAY_MS, event -> refresh.run());
        searchDelay.setRepeats(false);
        Runnable flushSearch = () ->
        {
            if (searchDelay.isRunning())
            {
                searchDelay.stop();
                refresh.run();
            }
        };
        Runnable selectSetup = () ->
        {
            flushSearch.run();
            if (setups.getSelectedValue() != null)
            {
                onSelect.accept(setups.getSelectedValue());
            }
        };
        select.addActionListener(event -> selectSetup.run());
        cancel.addActionListener(event -> onCancel.run());
        search.addActionListener(event -> selectSetup.run());
        setups.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseClicked(MouseEvent event)
            {
                if (event.getClickCount() == 2 && javax.swing.SwingUtilities.isLeftMouseButton(event))
                {
                    selectSetup.run();
                }
            }
        });
        categoryFilter.addActionListener(event ->
        {
            searchDelay.stop();
            refresh.run();
        });
        search.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent event) { searchDelay.restart(); }
            public void removeUpdate(DocumentEvent event) { searchDelay.restart(); }
            public void changedUpdate(DocumentEvent event) { searchDelay.restart(); }
        });
        refresh.run();
    }

    private void addLabel(String text)
    {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setBorder(BorderFactory.createEmptyBorder(5, 0, 2, 0));
        add(label);
    }
}
