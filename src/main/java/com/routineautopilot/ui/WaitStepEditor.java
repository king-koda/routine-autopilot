package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

class WaitStepEditor extends SidebarColumn
{
    private static final Color TEXT = new Color(231, 224, 207);
    private static final Color BUTTON = new Color(66, 61, 51);
    private static final Color GOLD = new Color(240, 190, 80);
    private final RoutineAutopilotPlugin plugin;
    private final RoutineStep existing;
    private final Consumer<RoutineStep> onSave;
    private final Runnable onCancel;
    private final JSpinner seconds;
    private InlineConditionEditor conditionEditor;
    private boolean isWaitingForCondition;

    WaitStepEditor(RoutineAutopilotPlugin plugin, RoutineStep existing, Consumer<RoutineStep> onSave, Runnable onCancel)
    {
        this.plugin = plugin;
        this.existing = existing;
        this.onSave = onSave;
        this.onCancel = onCancel;
        isWaitingForCondition = existing != null && existing.type == StepType.WAIT_CONDITION;
        int duration = existing == null ? 5 : Math.max(1, Math.min(3600, existing.waitSeconds));
        seconds = new JSpinner(new SpinnerNumberModel(duration, 1, 3600, 1));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        render();
    }

    private void render()
    {
        removeAll();
        JLabel title = new JLabel("Wait");
        title.setForeground(GOLD);
        add(title);
        JPanel modes = new JPanel(new GridLayout(1, 2, 3, 0));
        modes.setOpaque(false);
        addMode(modes, "Duration", false);
        addMode(modes, "Condition", true);
        add(modes);
        if (isWaitingForCondition)
        {
            if (conditionEditor == null)
            {
                conditionEditor = new InlineConditionEditor(plugin, existing == null ? null : existing.condition, condition ->
                {
                    RoutineStep step = new RoutineStep();
                    step.type = StepType.WAIT_CONDITION;
                    step.condition = condition;
                    step.waitSeconds = (Integer) seconds.getValue();
                    onSave.accept(step);
                }, onCancel, null);
            }
            add(conditionEditor);
        }
        else
        {
            JLabel duration = new JLabel("Seconds");
            duration.setForeground(TEXT);
            add(duration);
            add(seconds);
            SidebarButton save = new SidebarButton("Save wait", null, BUTTON, GOLD);
            save.addActionListener(event ->
            {
                RoutineStep step = new RoutineStep();
                step.type = StepType.WAIT_SECONDS;
                step.waitSeconds = (Integer) seconds.getValue();
                onSave.accept(step);
            });
            SidebarButton cancel = new SidebarButton("Cancel", null, BUTTON, TEXT);
            cancel.addActionListener(event -> onCancel.run());
            add(save);
            add(cancel);
        }
        revalidate();
        repaint();
    }

    private void addMode(JPanel modes, String name, boolean isConditionMode)
    {
        boolean isSelected = isWaitingForCondition == isConditionMode;
        SidebarButton button = new SidebarButton(name, null, isSelected ? GOLD : BUTTON, isSelected ? Color.BLACK : TEXT);
        button.addActionListener(event ->
        {
            if (isWaitingForCondition != isConditionMode)
            {
                isWaitingForCondition = isConditionMode;
                render();
            }
        });
        modes.add(button);
    }
}
