package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineTimer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.api.Skill;
import net.runelite.http.api.item.ItemPrice;

class InlineConditionEditor extends SidebarColumn
{
    private final RoutineAutopilotPlugin plugin;
    private final Routine routine;
    private RoutineCondition condition;
    private final Consumer<RoutineCondition> onSave;
    private final Runnable onCancel;
    private final Runnable onClear;
    private static final Color GOLD = new Color(240, 190, 80);
    private static final Color TEXT = new Color(231, 224, 207);
    private static final Color BUTTON = new Color(66, 61, 51);
    private static final Color BORDER = new Color(79, 70, 53);
    static final List<RoutineCondition.Kind> CONDITION_TYPES = List.of(
        RoutineCondition.Kind.INVENTORY_ITEM, RoutineCondition.Kind.EQUIPMENT_ITEM,
        RoutineCondition.Kind.BANK_ITEM, RoutineCondition.Kind.LOCATION, RoutineCondition.Kind.NPC_NEAR,
        RoutineCondition.Kind.OBJECT_NEAR, RoutineCondition.Kind.INTERFACE_OPEN,
        RoutineCondition.Kind.GAME_MESSAGE, RoutineCondition.Kind.SOUND_PLAYED, RoutineCondition.Kind.WORLD,
        RoutineCondition.Kind.TIMER_FINISHED
    );
    private final JLabel status = new JLabel();
    private final java.util.Map<RoutineCondition, String> selectedTargetNames = new java.util.IdentityHashMap<>();

    InlineConditionEditor(RoutineAutopilotPlugin plugin, RoutineCondition existing,
        Consumer<RoutineCondition> onSave, Runnable onCancel, Runnable onClear)
    {
        this(plugin, null, existing, onSave, onCancel, onClear);
    }

    InlineConditionEditor(RoutineAutopilotPlugin plugin, Routine routine, RoutineCondition existing,
        Consumer<RoutineCondition> onSave, Runnable onCancel, Runnable onClear)
    {
        this.plugin = plugin;
        this.routine = routine;
        this.condition = existing == null ? new RoutineCondition()
            : normalizeLocationChecks(convertNotEqualConditions(existing.copy()));
        this.onSave = onSave;
        this.onCancel = onCancel;
        this.onClear = onClear;
        setOpaque(false);
        status.setForeground(GOLD);
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(6, 0, 0, 0),
            BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(6, 6, 6, 6))));
        render();
    }

    private void render()
    {
        removeAll();
        add(label("Conditions", GOLD));
        add(createConditionPanel(condition, null, 0));
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 2));
        actions.setOpaque(false);
        JButton save = button("Save", true);
        save.addActionListener(event -> saveIfValid());
        JButton cancel = button("Cancel", false);
        cancel.addActionListener(event -> onCancel.run());
        actions.add(save);
        actions.add(cancel);
        if (onClear != null)
        {
            JButton clear = button("Clear", false);
            clear.addActionListener(event -> onClear.run());
            actions.add(clear);
        }
        add(actions);
        add(status);
        revalidate();
        repaint();
        java.awt.Container parent = getParent();
        if (parent != null)
        {
            parent.revalidate();
        }
    }

    boolean saveIfValid()
    {
        if (!condition.isValid(0))
        {
            status.setText("Complete all conditions first.");
            return false;
        }
        onSave.accept(condition.copy());
        return true;
    }

    private JPanel createConditionPanel(RoutineCondition current, RoutineCondition parent, int depth)
    {
        if (current.kind == RoutineCondition.Kind.NOT && current.children.size() == 1
            && !current.children.get(0).isGroup())
        {
            RoutineCondition child = current.children.get(0);
            return createLeafPanel(child, true, () -> replaceCondition(parent, current, child),
                parent == null ? null : () -> parent.children.remove(current));
        }
        if (!current.isGroup())
        {
            return createLeafPanel(current, false, () ->
            {
                RoutineCondition not = new RoutineCondition();
                not.kind = RoutineCondition.Kind.NOT;
                not.children.add(current);
                replaceCondition(parent, current, not);
            }, parent == null ? null : () -> parent.children.remove(current));
        }

        JPanel panel = conditionCard(depth);
        JPanel heading = new JPanel(new BorderLayout(3, 0));
        heading.setOpaque(false);
        if (current.kind == RoutineCondition.Kind.NOT)
        {
            heading.add(label("Not group (legacy)", GOLD), BorderLayout.CENTER);
        }
        else
        {
            JPanel operators = new JPanel(new java.awt.GridLayout(1, 2, 3, 0));
            operators.setOpaque(false);
            for (RoutineCondition.Kind operator : new RoutineCondition.Kind[]{
                RoutineCondition.Kind.ALL, RoutineCondition.Kind.ANY})
            {
                JButton choice = button(operator == RoutineCondition.Kind.ALL ? "All" : "Any", current.kind == operator);
                choice.setToolTipText(operator == RoutineCondition.Kind.ALL
                    ? "Every condition in this group must match" : "At least one condition in this group must match");
                choice.addActionListener(event ->
                {
                    current.kind = operator;
                    render();
                });
                operators.add(choice);
            }
            heading.add(operators, BorderLayout.CENTER);
        }
        if (parent != null)
        {
            JButton remove = button("×", false);
            remove.setToolTipText("Remove group");
            remove.addActionListener(event ->
            {
                parent.children.remove(current);
                render();
            });
            heading.add(remove, BorderLayout.EAST);
        }
        panel.add(heading);
        panel.add(label(current.kind == RoutineCondition.Kind.ALL ? "Every condition must match"
            : current.kind == RoutineCondition.Kind.ANY ? "At least one must match" : "Existing negated group", TEXT));
        for (RoutineCondition child : current.children)
        {
            panel.add(createConditionPanel(child, current, depth + 1));
        }
        if (current.kind != RoutineCondition.Kind.NOT && depth < 5 && current.children.size() < 30)
        {
            if (current.children.isEmpty())
            {
                panel.add(label("No conditions yet", TEXT));
            }
            JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
            actions.setOpaque(false);
            JButton addCondition = iconButton(SidebarIcon.Symbol.CONDITION_ADD, "Add condition");
            addCondition.addActionListener(event ->
            {
                javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
                for (RoutineCondition.Kind kind : availableConditionTypes())
                {
                    javax.swing.JMenuItem item = new javax.swing.JMenuItem(kind.toString());
                    item.addActionListener(action ->
                    {
                        RoutineCondition child = new RoutineCondition();
                        child.kind = kind;
                        if (kind == RoutineCondition.Kind.WORLD)
                        {
                            child.comparison = RoutineCondition.Comparison.EQUAL;
                            child.value = 0;
                        }
                        initialiseLocationSelection(child);
                        current.children.add(child);
                        render();
                    });
                    menu.add(item);
                }
                menu.show(addCondition, 0, addCondition.getHeight());
            });
            actions.add(addCondition);
            JButton addGroup = iconButton(SidebarIcon.Symbol.GROUP_ADD, "Add group");
            addGroup.addActionListener(event ->
            {
                RoutineCondition group = new RoutineCondition();
                group.kind = RoutineCondition.Kind.ALL;
                current.children.add(group);
                render();
            });
            actions.add(addGroup);
            panel.add(actions);
        }
        return panel;
    }

    private JPanel createLeafPanel(RoutineCondition current, boolean isNegated, Runnable toggleNot, Runnable remove)
    {
        JPanel panel = conditionCard(1);
        JPanel heading = new JPanel(new BorderLayout(3, 0));
        heading.setOpaque(false);
        List<RoutineCondition.Kind> types = new java.util.ArrayList<>(availableConditionTypes());
        // Keep older saved conditions editable without offering technical or retired types for new rules.
        if (!types.contains(current.kind))
        {
            types.add(current.kind);
        }
        JComboBox<RoutineCondition.Kind> kind = new JComboBox<>(types.toArray(new RoutineCondition.Kind[0]));
        styleCombo(kind);
        kind.setSelectedItem(current.kind);
        kind.addActionListener(event ->
        {
            RoutineCondition.Kind selected = (RoutineCondition.Kind) kind.getSelectedItem();
            if (selected != null && selected != current.kind)
            {
                current.kind = selected;
                current.id = -1;
                if (selected == RoutineCondition.Kind.LOCATION)
                {
                    current.comparison = RoutineCondition.Comparison.AT_LEAST;
                    current.value = 1;
                }
                if (selected == RoutineCondition.Kind.WORLD)
                {
                    current.comparison = RoutineCondition.Comparison.EQUAL;
                    current.value = 0;
                }
                selectedTargetNames.remove(current);
                initialiseLocationSelection(current);
                render();
            }
        });
        heading.add(kind, BorderLayout.CENTER);
        if (remove != null)
        {
            JButton delete = button("×", false);
            delete.setToolTipText("Remove condition");
            delete.addActionListener(event ->
            {
                remove.run();
                render();
            });
            heading.add(delete, BorderLayout.EAST);
        }
        panel.add(heading);
        JCheckBox not = new JCheckBox("Not", isNegated);
        not.setHorizontalTextPosition(javax.swing.SwingConstants.LEFT);
        not.setOpaque(false);
        not.setForeground(TEXT);
        not.setToolTipText("Match when this condition is false");
        not.addActionListener(event ->
        {
            toggleNot.run();
            render();
        });
        panel.add(not);
        addConditionFields(panel, current);
        return panel;
    }

    private void replaceCondition(RoutineCondition parent, RoutineCondition current, RoutineCondition replacement)
    {
        if (parent == null)
        {
            condition = replacement;
        }
        else
        {
            int index = parent.children.indexOf(current);
            if (index >= 0)
            {
                parent.children.set(index, replacement);
            }
        }
    }

    private JPanel conditionCard(int depth)
    {
        JPanel panel = new SidebarColumn();
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(4, Math.min(depth, 3) * 3, 4, 0),
            BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(5, 5, 5, 5))));
        return panel;
    }

    private JLabel label(String text, Color color)
    {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        return label;
    }

    private SidebarButton button(String text, boolean isSelected)
    {
        SidebarButton button = new SidebarButton(text, null, isSelected ? GOLD : BUTTON, isSelected ? Color.BLACK : TEXT);
        button.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        return button;
    }

    private SidebarButton iconButton(SidebarIcon.Symbol symbol, String description)
    {
        SidebarButton button = new SidebarButton("", symbol, BUTTON, TEXT);
        button.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        button.setToolTipText(description);
        button.getAccessibleContext().setAccessibleName(description);
        return button;
    }

    private List<RoutineCondition.Kind> availableConditionTypes()
    {
        if (routine != null)
        {
            return CONDITION_TYPES;
        }
        java.util.List<RoutineCondition.Kind> types = new java.util.ArrayList<>(CONDITION_TYPES);
        types.remove(RoutineCondition.Kind.TIMER_FINISHED);
        return types;
    }

    private void addConditionFields(JPanel panel, RoutineCondition current)
    {
        RoutineCondition.Kind kind = current.kind;
        if (kind == RoutineCondition.Kind.TIMER_FINISHED)
        {
            panel.add(label("Timer", TEXT));
            List<RoutineTimer> timers = routine == null || routine.timers == null ? List.of() : routine.timers;
            JComboBox<RoutineTimer> timer = new JComboBox<>();
            styleCombo(timer);
            timer.addItem(null);
            for (RoutineTimer definition : timers)
            {
                timer.addItem(definition);
                if (java.util.Objects.equals(definition.id, current.timerId))
                {
                    timer.setSelectedItem(definition);
                }
            }
            timer.setRenderer((items, definition, index, selected, focused) ->
                new DefaultListCellRenderer().getListCellRendererComponent(items,
                    definition == null ? "Select a timer" : definition.name, index, selected, focused));
            timer.addActionListener(event ->
            {
                RoutineTimer selected = (RoutineTimer) timer.getSelectedItem();
                current.timerId = selected == null ? null : selected.id;
                current.timerName = selected == null ? null : selected.name;
            });
            panel.add(timer);
            if (timers.isEmpty())
            {
                panel.add(label("Create a timer from the Timers menu first.", TEXT));
            }
            return;
        }
        if (kind == RoutineCondition.Kind.WORLD)
        {
            addNumberField(panel, "World number", current.value, value -> current.value = value);
            return;
        }
        if (kind == RoutineCondition.Kind.GAME_MESSAGE || kind == RoutineCondition.Kind.SOUND_PLAYED)
        {
            if (kind == RoutineCondition.Kind.GAME_MESSAGE)
            {
                panel.add(label("Message contains", TEXT));
                JTextField message = new JTextField(current.message);
                styleField(message);
                message.getDocument().addDocumentListener(new DocumentListener()
                {
                    public void insertUpdate(DocumentEvent event) { current.message = message.getText(); }
                    public void removeUpdate(DocumentEvent event) { current.message = message.getText(); }
                    public void changedUpdate(DocumentEvent event) { current.message = message.getText(); }
                });
                panel.add(message);
            }
            else
            {
                JButton capture = new JButton("Capture next sound");
                styleButton(capture);
                capture.setToolTipText("The next game sound, including background sounds, supplies the ID");
                capture.addActionListener(event -> plugin.captureNextSound(id ->
                {
                    current.id = id;
                    render();
                }));
                panel.add(capture);
                addNumberField(panel, "Sound ID", current.id, value -> current.id = value);
            }
            addNumberField(panel, "Within last N seconds (1–300)", current.withinSeconds,
                value -> current.withinSeconds = value);
            return;
        }
        if (kind == RoutineCondition.Kind.LOCATION)
        {
            panel.add(label(current.x > 0 && current.y > 0
                ? "Tile: " + current.x + ", " + current.y + " · plane " + current.plane : "No tile selected", GOLD));
            JButton here = new JButton("Use current tile");
            styleButton(here);
            here.addActionListener(event -> plugin.readPlayerLocation(location ->
            {
                if (location != null)
                {
                    current.x = location.getX();
                    current.y = location.getY();
                    current.plane = location.getPlane();
                    render();
                }
            }));
            panel.add(here);
            JButton select = new JButton("Select tile in game");
            styleButton(select);
            select.addActionListener(event -> plugin.beginTileSelection(location ->
            {
                if (location == null)
                {
                    return;
                }
                current.x = location.getX();
                current.y = location.getY();
                current.plane = location.getPlane();
                render();
            }));
            panel.add(select);
        }
        else if (kind == RoutineCondition.Kind.NPC_NEAR || kind == RoutineCondition.Kind.OBJECT_NEAR)
        {
            boolean isNpc = kind == RoutineCondition.Kind.NPC_NEAR;
            String targetName = selectedTargetNames.get(current);
            String targetDescription = current.id < 0 ? "Nothing selected"
                : (targetName == null ? (isNpc ? "NPC" : "Object") : targetName) + " (" + current.id + ")";
            panel.add(label(targetDescription, GOLD));
            JButton select = new JButton(isNpc ? "Select NPC in game" : "Select object in game");
            styleButton(select);
            select.addActionListener(event ->
            {
                if (isNpc)
                {
                    plugin.beginNpcSelection(selected ->
                    {
                        if (selected != null)
                        {
                            current.id = selected.id;
                            selectedTargetNames.put(current, selected.name);
                            render();
                        }
                    });
                }
                else
                {
                    plugin.beginObjectSelection((id, name) ->
                    {
                        if (id != null)
                        {
                            current.id = id;
                            selectedTargetNames.put(current, name);
                            render();
                        }
                    });
                }
            });
            panel.add(select);
            addNumberField(panel, isNpc ? "NPC ID (optional alternative)" : "Object ID (optional alternative)",
                current.id, value -> current.id = value);
        }
        else if (kind == RoutineCondition.Kind.INTERFACE_OPEN)
        {
            addInterfaceSearch(panel, current);
        }
        else if (kind == RoutineCondition.Kind.SKILL_LEVEL)
        {
            JComboBox<Skill> skills = new JComboBox<>(Skill.values());
            styleCombo(skills);
            skills.setRenderer((list, skill, index, selected, focused) ->
                new DefaultListCellRenderer().getListCellRendererComponent(list,
                    skill == null ? "" : readableName(skill.name()), index, selected, focused));
            try
            {
                skills.setSelectedItem(Skill.valueOf(current.skill));
            }
            catch (IllegalArgumentException | NullPointerException ignored)
            {
                skills.setSelectedItem(Skill.ATTACK);
            }
            skills.addActionListener(event -> current.skill = ((Skill) skills.getSelectedItem()).name());
            panel.add(new JLabel("Skill"));
            panel.add(skills);
            JCheckBox boosted = new JCheckBox("Use boosted level", current.useBoostedLevel);
            boosted.setHorizontalTextPosition(javax.swing.SwingConstants.LEFT);
            boosted.setOpaque(false);
            boosted.addActionListener(event -> current.useBoostedLevel = boosted.isSelected());
            panel.add(boosted);
        }
        else if (kind != RoutineCondition.Kind.SLAYER_REMAINING
            && kind != RoutineCondition.Kind.INVENTORY_CLUE_SCROLL
            && kind != RoutineCondition.Kind.INVENTORY_HERB_SEED)
        {
            if (kind == RoutineCondition.Kind.INVENTORY_ITEM || kind == RoutineCondition.Kind.EQUIPMENT_ITEM
                || kind == RoutineCondition.Kind.BANK_ITEM)
            {
                addItemSearch(panel, current);
            }
            else
            {
                addNumberField(panel, "ID", current.id, value -> current.id = value);
            }
        }
        if (kind == RoutineCondition.Kind.LOCATION || kind == RoutineCondition.Kind.NPC_NEAR
            || kind == RoutineCondition.Kind.OBJECT_NEAR)
        {
            addNumberField(panel, "Radius in tiles (0–32)", current.radius, value -> current.radius = value);
        }
        if (kind == RoutineCondition.Kind.LOCATION && isStandardLocationCheck(current))
        {
            return;
        }
        java.util.List<RoutineCondition.Comparison> comparisons = new java.util.ArrayList<>(List.of(
            RoutineCondition.Comparison.AT_LEAST, RoutineCondition.Comparison.AT_MOST, RoutineCondition.Comparison.EQUAL));
        JComboBox<RoutineCondition.Comparison> comparison = new JComboBox<>(
            comparisons.toArray(new RoutineCondition.Comparison[0]));
        styleCombo(comparison);
        comparison.setSelectedItem(current.comparison);
        comparison.addActionListener(event -> current.comparison = (RoutineCondition.Comparison) comparison.getSelectedItem());
        panel.add(new JLabel("Compare"));
        panel.add(comparison);
        addNumberField(panel, "Value", current.value, value -> current.value = value);
    }

    private void addItemSearch(JPanel panel, RoutineCondition current)
    {
        JTextField query = new JTextField();
        styleField(query);
        query.setToolTipText("Filter items by name");
        javax.swing.DefaultListModel<ItemPrice> results = new javax.swing.DefaultListModel<>();
        javax.swing.JList<ItemPrice> list = new javax.swing.JList<>(results);
        list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(4);
        list.setFixedCellHeight(24);
        list.setBackground(new Color(34, 33, 30));
        list.setForeground(TEXT);
        list.setSelectionBackground(GOLD);
        list.setSelectionForeground(Color.BLACK);
        list.setCellRenderer((items, item, index, selected, focused) ->
            new DefaultListCellRenderer().getListCellRendererComponent(items,
                item == null ? "" : item.getName(), index, selected, focused));
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(list);
        scroll.setPreferredSize(new Dimension(180, 100));
        scroll.setMinimumSize(new Dimension(80, 100));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        String selectedName = "No item selected";
        if (current.id >= 0)
        {
            net.runelite.api.ItemComposition item = plugin.getItemManager().getItemComposition(current.id);
            selectedName = item == null ? "Item " + current.id : item.getName();
        }
        JLabel selectedItem = label("Selected item: " + selectedName, GOLD);
        Runnable find = () ->
        {
            String text = query.getText().trim();
            java.util.List<ItemPrice> matches = plugin.getItemManager().search(text);
            matches.sort(java.util.Comparator.comparing(ItemPrice::getName, ItemSearchRanking.forQuery(text)));
            results.clear();
            results.addAll(matches);
            list.clearSelection();
            if (!text.isEmpty())
            {
                if (!matches.isEmpty())
                {
                    list.setSelectedIndex(0);
                    list.ensureIndexIsVisible(0);
                }
                return;
            }
            for (int index = 0; index < matches.size(); index++)
            {
                if (matches.get(index).getId() == current.id)
                {
                    list.setSelectedIndex(index);
                    list.ensureIndexIsVisible(index);
                    break;
                }
            }
        };
        javax.swing.Timer searchDelay = new javax.swing.Timer(350, event -> find.run());
        searchDelay.setRepeats(false);
        query.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent event) { searchDelay.restart(); }
            public void removeUpdate(DocumentEvent event) { searchDelay.restart(); }
            public void changedUpdate(DocumentEvent event) { searchDelay.restart(); }
        });
        query.addActionListener(event ->
        {
            if (searchDelay.isRunning())
            {
                searchDelay.stop();
                find.run();
            }
            selectItem(list, current, selectedItem);
        });
        list.addMouseListener(new java.awt.event.MouseAdapter()
        {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event)
            {
                int index = list.locationToIndex(event.getPoint());
                if (index >= 0 && list.getCellBounds(index, index).contains(event.getPoint()))
                {
                    list.setSelectedIndex(index);
                    selectItem(list, current, selectedItem);
                }
            }
        });
        list.getInputMap().put(javax.swing.KeyStroke.getKeyStroke("ENTER"), "selectItem");
        list.getActionMap().put("selectItem", new javax.swing.AbstractAction()
        {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event)
            {
                selectItem(list, current, selectedItem);
            }
        });
        for (int direction : new int[]{-1, 1})
        {
            String action = direction < 0 ? "previousItem" : "nextItem";
            query.getInputMap().put(javax.swing.KeyStroke.getKeyStroke(direction < 0 ? "UP" : "DOWN"), action);
            query.getActionMap().put(action, new javax.swing.AbstractAction()
            {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent event)
                {
                    if (searchDelay.isRunning())
                    {
                        searchDelay.stop();
                        find.run();
                    }
                    if (results.isEmpty())
                    {
                        return;
                    }
                    int index = Math.max(0, Math.min(results.size() - 1, list.getSelectedIndex() + direction));
                    list.setSelectedIndex(index);
                    list.ensureIndexIsVisible(index);
                }
            });
        }
        panel.add(selectedItem);
        panel.add(query);
        panel.add(scroll);
        find.run();
    }

    static void selectItem(javax.swing.JList<ItemPrice> list, RoutineCondition condition, JLabel selectedItem)
    {
        ItemPrice selected = list.getSelectedValue();
        if (selected == null)
        {
            return;
        }
        condition.id = selected.getId();
        selectedItem.setText("Selected item: " + selected.getName());
    }

    private void initialiseLocationSelection(RoutineCondition condition)
    {
        if (condition.kind == RoutineCondition.Kind.LOCATION && condition.x == 0 && condition.y == 0)
        {
            condition.x = -1;
            condition.y = -1;
        }
    }

    private void addInterfaceSearch(JPanel panel, RoutineCondition current)
    {
        JTextField query = new JTextField();
        styleField(query);
        query.setToolTipText("Search interfaces by name or ID");
        JComboBox<InterfaceChoices.Choice> choices = new JComboBox<>();
        styleCombo(choices);
        boolean[] isUpdating = {false};
        Runnable updateChoices = () ->
        {
            isUpdating[0] = true;
            List<InterfaceChoices.Choice> matches = InterfaceChoices.search(query.getText());
            InterfaceChoices.Choice selected = null;
            for (InterfaceChoices.Choice choice : matches)
            {
                if (choice.id == current.id)
                {
                    selected = choice;
                }
            }
            choices.setModel(new javax.swing.DefaultComboBoxModel<>(matches.toArray(new InterfaceChoices.Choice[0])));
            choices.setSelectedItem(selected);
            isUpdating[0] = false;
        };
        updateChoices.run();
        query.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent event) { updateChoices.run(); }
            public void removeUpdate(DocumentEvent event) { updateChoices.run(); }
            public void changedUpdate(DocumentEvent event) { updateChoices.run(); }
        });
        choices.addActionListener(event ->
        {
            InterfaceChoices.Choice selected = (InterfaceChoices.Choice) choices.getSelectedItem();
            if (!isUpdating[0] && selected != null)
            {
                current.id = selected.id;
            }
        });
        panel.add(label("Search interfaces", TEXT));
        panel.add(query);
        panel.add(choices);
    }

    static boolean isStandardLocationCheck(RoutineCondition condition)
    {
        return condition.kind == RoutineCondition.Kind.LOCATION && condition.comparison != null
            && !condition.comparison.matches(0, condition.value) && condition.comparison.matches(1, condition.value);
    }

    static RoutineCondition normalizeLocationChecks(RoutineCondition condition)
    {
        if (condition.isGroup())
        {
            for (int index = 0; index < condition.children.size(); index++)
            {
                condition.children.set(index, normalizeLocationChecks(condition.children.get(index)));
            }
            return condition;
        }
        if (condition.kind != RoutineCondition.Kind.LOCATION || condition.comparison == null)
        {
            return condition;
        }
        boolean matchesInside = condition.comparison.matches(1, condition.value);
        boolean matchesOutside = condition.comparison.matches(0, condition.value);
        if (matchesInside == matchesOutside)
        {
            // Preserve unusual legacy comparisons that always match or never match.
            return condition;
        }
        condition.comparison = RoutineCondition.Comparison.AT_LEAST;
        condition.value = 1;
        if (matchesInside)
        {
            return condition;
        }
        RoutineCondition not = new RoutineCondition();
        not.kind = RoutineCondition.Kind.NOT;
        not.children.add(condition);
        return not;
    }

    static RoutineCondition convertNotEqualConditions(RoutineCondition condition)
    {
        if (condition.isGroup())
        {
            for (int index = 0; index < condition.children.size(); index++)
            {
                condition.children.set(index, convertNotEqualConditions(condition.children.get(index)));
            }
            return condition;
        }
        if (condition.comparison != RoutineCondition.Comparison.NOT_EQUAL)
        {
            return condition;
        }
        condition.comparison = RoutineCondition.Comparison.EQUAL;
        RoutineCondition not = new RoutineCondition();
        not.kind = RoutineCondition.Kind.NOT;
        not.children.add(condition);
        return not;
    }

    private void addNumberField(JPanel panel, String label, int initial, IntConsumer onChange)
    {
        panel.add(label(label, TEXT));
        JTextField field = new JTextField(String.valueOf(initial));
        styleField(field);
        field.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent event) { update(); }
            public void removeUpdate(DocumentEvent event) { update(); }
            public void changedUpdate(DocumentEvent event) { update(); }

            private void update()
            {
                try
                {
                    onChange.accept(Integer.parseInt(field.getText().trim()));
                }
                catch (NumberFormatException exception)
                {
                    onChange.accept(-1);
                }
            }
        });
        panel.add(field);
    }

    private void styleCombo(JComboBox<?> combo)
    {
        combo.setBackground(BUTTON);
        combo.setForeground(TEXT);
    }

    private void styleField(JTextField field)
    {
        field.setBackground(new Color(34, 33, 30));
        field.setForeground(TEXT);
        field.setCaretColor(GOLD);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(3, 4, 3, 4)));
    }

    private void styleButton(JButton button)
    {
        button.setBackground(BUTTON);
        button.setForeground(TEXT);
        button.setFocusPainted(false);
    }

    private static String readableName(String name)
    {
        String lower = name.toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
