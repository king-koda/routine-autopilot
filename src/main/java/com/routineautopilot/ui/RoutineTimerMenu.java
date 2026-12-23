package com.routineautopilot.ui;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.RoutineTimer;
import com.routineautopilot.model.RoutineTimerReferences;
import com.routineautopilot.playback.RoutineTimers;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

class RoutineTimerMenu
{
    static void install(JButton button, Routine routine, RoutineTimers timers, Runnable save)
    {
        button.setToolTipText("View or add timers for this routine");
        JPopupMenu[] openMenu = new JPopupMenu[1];
        Runnable showMenu = () ->
        {
            if (!button.isShowing() || (openMenu[0] != null && openMenu[0].isVisible()))
            {
                return;
            }
            JPopupMenu menu = new JPopupMenu();
            openMenu[0] = menu;
            java.util.Map<RoutineTimer, JMenu> timerMenus = new java.util.LinkedHashMap<>();
            JMenuItem add = new JMenuItem("New timer");
            add.addActionListener(event -> editTimer(button, routine, null, save));
            menu.add(add);
            if (routine.timers != null && !routine.timers.isEmpty())
            {
                menu.addSeparator();
                for (RoutineTimer timer : routine.timers)
                {
                    JMenu timerMenu = new JMenu(timerLabel(timer, timers));
                    timerMenus.put(timer, timerMenu);
                    JMenuItem edit = new JMenuItem("Edit timer");
                    edit.addActionListener(event -> editTimer(button, routine, timer, save));
                    timerMenu.add(edit);
                    JMenuItem delete = new JMenuItem("Delete timer");
                    delete.setEnabled(!RoutineTimerReferences.isUsed(routine, timer.id));
                    delete.setToolTipText("Remove references to this timer before deleting it");
                    delete.addActionListener(event ->
                    {
                        routine.timers.remove(timer);
                        save.run();
                    });
                    timerMenu.add(delete);
                    menu.add(timerMenu);
                }
            }
            if (timers != null && !timerMenus.isEmpty())
            {
                javax.swing.Timer refresh = new javax.swing.Timer(1000, event ->
                    timerMenus.forEach((timer, timerMenu) -> timerMenu.setText(timerLabel(timer, timers))));
                menu.addPopupMenuListener(new javax.swing.event.PopupMenuListener()
                {
                    public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent event) { refresh.start(); }
                    public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent event) { refresh.stop(); }
                    public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) { refresh.stop(); }
                });
            }
            menu.show(button, 0, button.getHeight());
        };
        javax.swing.Timer hover = new javax.swing.Timer(450, event -> showMenu.run());
        hover.setRepeats(false);
        button.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseEntered(MouseEvent event)
            {
                hover.restart();
            }

            @Override
            public void mouseExited(MouseEvent event)
            {
                hover.stop();
            }
        });
        button.addActionListener(event ->
        {
            hover.stop();
            showMenu.run();
        });
    }

    static JMenu actionMenu(Routine routine, Consumer<RoutineStep> onSelect)
    {
        JMenu menu = new JMenu("Timer action");
        menu.setIcon(new SidebarIcon(SidebarIcon.Symbol.CLOCK, new Color(240, 190, 80)));
        if (routine.timers == null || routine.timers.isEmpty())
        {
            JMenuItem empty = new JMenuItem("Create a timer from Timers first");
            empty.setEnabled(false);
            menu.add(empty);
            return menu;
        }
        for (RoutineTimer timer : routine.timers)
        {
            JMenu timerMenu = new JMenu(timer.name);
            for (RoutineTimer.Action action : RoutineTimer.Action.values())
            {
                JMenuItem item = new JMenuItem(action.toString());
                item.addActionListener(event ->
                {
                    RoutineStep step = new RoutineStep();
                    step.type = com.routineautopilot.model.StepType.TIMER_ACTION;
                    step.timerId = timer.id;
                    step.timerName = timer.name;
                    step.timerAction = action;
                    onSelect.accept(step);
                });
                timerMenu.add(item);
            }
            menu.add(timerMenu);
        }
        return menu;
    }

    private static void editTimer(JButton parent, Routine routine, RoutineTimer timer, Runnable save)
    {
        JTextField name = new JTextField(timer == null ? "" : timer.name, 18);
        int seconds = timer == null ? 60 : Math.max(1, Math.min(86400, timer.durationSeconds));
        JSpinner duration = new JSpinner(new SpinnerNumberModel(seconds, 1, 86400, 1));
        JPanel fields = new JPanel(new java.awt.GridLayout(0, 1, 0, 5));
        fields.add(new JLabel("Timer name"));
        fields.add(name);
        fields.add(new JLabel("Duration in seconds"));
        fields.add(duration);
        while (JOptionPane.showConfirmDialog(parent, fields, timer == null ? "New timer" : "Edit timer",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION)
        {
            if (name.getText().trim().isEmpty())
            {
                name.requestFocusInWindow();
                continue;
            }
            RoutineTimer updated = timer == null ? new RoutineTimer() : timer;
            updated.name = name.getText().trim();
            updated.durationSeconds = (Integer) duration.getValue();
            if (timer == null)
            {
                if (routine.timers == null)
                {
                    routine.timers = new java.util.ArrayList<>();
                }
                routine.timers.add(updated);
            }
            else
            {
                for (RoutineStep step : routine.steps)
                {
                    if (updated.id.equals(step.timerId))
                    {
                        step.timerName = updated.name;
                    }
                    renameConditionTimer(step.condition, updated);
                }
                renameConditionTimer(routine.suggestWhen, updated);
            }
            save.run();
            return;
        }
    }

    private static void renameConditionTimer(RoutineCondition condition, RoutineTimer timer)
    {
        if (condition == null)
        {
            return;
        }
        if (timer.id.equals(condition.timerId))
        {
            condition.timerName = timer.name;
        }
        if (condition.children != null)
        {
            condition.children.forEach(child -> renameConditionTimer(child, timer));
        }
    }

    private static String formatTime(int seconds)
    {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static String timerLabel(RoutineTimer timer, RoutineTimers timers)
    {
        Integer remaining = timers == null ? null : timers.remainingSeconds(timer.id);
        if (remaining == null)
        {
            return timer.name + " · " + formatTime(timer.durationSeconds);
        }
        String status = remaining == 0 ? "finished" : timers.isRunning(timer.id) ? "running" : "stopped";
        return timer.name + " · " + formatTime(remaining) + " " + status;
    }
}
