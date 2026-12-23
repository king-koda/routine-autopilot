package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.Routine;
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
    private final Routine routine;
    private final RoutineStep existing;
    private final Consumer<RoutineStep> onChange;
    private final Runnable onClose;
    private final Runnable onModeChanged;
    private final JSpinner seconds;
    private InlineConditionEditor conditionEditor;
    private boolean isWaitingForCondition;

    WaitStepEditor(RoutineAutopilotPlugin plugin, RoutineStep existing, Consumer<RoutineStep> onChange, Runnable onClose)
    {
        this(plugin, null, existing, onChange, onClose, () -> {});
    }

    WaitStepEditor(RoutineAutopilotPlugin plugin, RoutineStep existing, Consumer<RoutineStep> onChange,
        Runnable onClose, Runnable onModeChanged)
    {
        this(plugin, null, existing, onChange, onClose, onModeChanged);
    }

    WaitStepEditor(RoutineAutopilotPlugin plugin, Routine routine, RoutineStep existing, Consumer<RoutineStep> onChange,
        Runnable onClose, Runnable onModeChanged)
    {
        this.plugin = plugin;
        this.routine = routine;
        this.existing = existing;
        this.onChange = onChange;
        this.onClose = onClose;
        this.onModeChanged = onModeChanged;
        isWaitingForCondition = existing.type == StepType.WAIT_CONDITION;
        int duration = Math.max(1, Math.min(3600, existing.waitSeconds));
        seconds = new JSpinner(new SpinnerNumberModel(duration, 1, 3600, 1));
        seconds.addChangeListener(event ->
        {
            if (!isWaitingForCondition)
            {
                saveDuration();
            }
        });
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        render();
    }

    boolean isWaitingForCondition()
    {
        return isWaitingForCondition;
    }

    boolean finishConditionIfValid()
    {
        return !isWaitingForCondition || (conditionEditor != null && conditionEditor.saveIfValid());
    }

    private void render()
    {
        removeAll();
        JLabel title = new JLabel("Wait for");
        title.setForeground(GOLD);
        add(title);
        JPanel modes = new JPanel(new GridLayout(1, 2, 3, 0));
        modes.setOpaque(false);
        addMode(modes, "Duration", SidebarIcon.Symbol.CLOCK, false);
        addMode(modes, "Condition", SidebarIcon.Symbol.CONDITION_ADD, true);
        add(modes);
        if (isWaitingForCondition)
        {
            if (conditionEditor == null)
            {
                conditionEditor = new InlineConditionEditor(plugin, routine, existing.condition, condition ->
                {
                    RoutineStep step = new RoutineStep();
                    step.type = StepType.WAIT_CONDITION;
                    step.condition = condition;
                    step.waitSeconds = (Integer) seconds.getValue();
                    onChange.accept(step);
                }, onClose, null);
            }
            add(conditionEditor);
        }
        else
        {
            JLabel duration = new JLabel("Seconds");
            duration.setForeground(TEXT);
            add(duration);
            add(seconds);
        }
        revalidate();
        repaint();
    }

    private void saveDuration()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WAIT_SECONDS;
        step.waitSeconds = (Integer) seconds.getValue();
        onChange.accept(step);
    }

    private void addMode(JPanel modes, String name, SidebarIcon.Symbol icon, boolean isConditionMode)
    {
        boolean isSelected = isWaitingForCondition == isConditionMode;
        SidebarButton button = new SidebarButton(name, icon, isSelected ? GOLD : BUTTON, isSelected ? Color.BLACK : TEXT);
        button.addActionListener(event ->
        {
            if (isWaitingForCondition == isConditionMode)
            {
                return;
            }
            isWaitingForCondition = isConditionMode;
            if (!isConditionMode)
            {
                saveDuration();
            }
            render();
            onModeChanged.run();
        });
        modes.add(button);
    }
}
