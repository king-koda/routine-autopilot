package com.routineautopilot.ui;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.StepType;
import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.AbstractButton;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WaitStepEditorTest
{
    @Test
    public void savesTheSelectedDuration()
    {
        AtomicReference<RoutineStep> saved = new AtomicReference<>();
        runOnEventThread(() ->
        {
            RoutineStep existing = new RoutineStep();
            existing.type = StepType.WAIT_SECONDS;
            WaitStepEditor editor = new WaitStepEditor(null, existing, saved::set, () -> {});
            JSpinner seconds = findSpinner(editor);
            assertNotNull(seconds);
            seconds.setValue(12);
        });
        assertEquals(StepType.WAIT_SECONDS, saved.get().type);
        assertEquals(12, saved.get().waitSeconds);
    }

    @Test
    public void switchesBetweenConditionAndDuration()
    {
        runOnEventThread(() ->
        {
            RoutineStep existing = new RoutineStep();
            existing.type = StepType.WAIT_CONDITION;
            WaitStepEditor editor = new WaitStepEditor(null, existing, step -> {}, () -> {});
            assertNotNull(findButton(editor, "Save"));
            findButton(editor, "Duration").doClick();
            assertNotNull(findSpinner(editor));
            findButton(editor, "Condition").doClick();
            assertNotNull(findButton(editor, "Save"));
        });
    }

    @Test
    public void notifiesTheParentWhenTheWaitModeChanges()
    {
        runOnEventThread(() ->
        {
            RoutineStep existing = new RoutineStep();
            existing.type = StepType.WAIT_SECONDS;
            AtomicInteger modeChanges = new AtomicInteger();
            WaitStepEditor editor = new WaitStepEditor(null, existing, step -> {}, () -> {}, modeChanges::incrementAndGet);

            assertFalse(editor.isWaitingForCondition());
            findButton(editor, "Condition").doClick();
            assertTrue(editor.isWaitingForCondition());
            assertEquals(1, modeChanges.get());
            findButton(editor, "Duration").doClick();
            assertFalse(editor.isWaitingForCondition());
            assertEquals(2, modeChanges.get());
        });
    }

    @Test
    public void requiresAConditionBeforeLeavingConditionMode()
    {
        runOnEventThread(() ->
        {
            RoutineStep existing = new RoutineStep();
            existing.type = StepType.WAIT_SECONDS;
            WaitStepEditor editor = new WaitStepEditor(null, existing, step -> {}, () -> {});

            assertNull(findButton(editor, "Close settings"));
            findButton(editor, "Condition").doClick();
            assertFalse(editor.finishConditionIfValid());
            findButton(editor, "Duration").doClick();
            assertTrue(editor.finishConditionIfValid());
        });
    }

    @Test
    public void allowsLeavingAnExistingValidWaitCondition()
    {
        runOnEventThread(() ->
        {
            RoutineStep existing = new RoutineStep();
            existing.type = StepType.WAIT_CONDITION;
            existing.condition = new RoutineCondition();
            existing.condition.kind = RoutineCondition.Kind.LOCATION;
            existing.condition.x = 3200;
            existing.condition.y = 3200;
            WaitStepEditor editor = new WaitStepEditor(null, existing, step -> {}, () -> {});

            assertTrue(editor.finishConditionIfValid());
        });
    }

    private AbstractButton findButton(Container container, String text)
    {
        for (Component child : container.getComponents())
        {
            if (child instanceof AbstractButton && text.equals(((AbstractButton) child).getText()))
            {
                return (AbstractButton) child;
            }
            if (child instanceof Container)
            {
                AbstractButton found = findButton((Container) child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private JSpinner findSpinner(Container container)
    {
        for (Component child : container.getComponents())
        {
            if (child instanceof JSpinner) return (JSpinner) child;
            if (child instanceof Container)
            {
                JSpinner found = findSpinner((Container) child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void runOnEventThread(Runnable action)
    {
        try
        {
            SwingUtilities.invokeAndWait(action);
        }
        catch (Exception exception)
        {
            throw new AssertionError(exception);
        }
    }
}
