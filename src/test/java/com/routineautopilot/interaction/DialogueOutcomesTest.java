package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import net.runelite.api.widgets.WidgetID;
import org.junit.Test;
import static org.junit.Assert.*;

public class DialogueOutcomesTest
{
    @Test
    public void matchesTheChoiceTextAcrossFormattingChanges()
    {
        assertTrue(DialogueOutcomes.matchesChoice("Yes, please.", "<col=ffffff>Yes, please.</col>"));
        assertFalse(DialogueOutcomes.matchesChoice("Yes, please.", "No, thanks."));
        assertFalse(DialogueOutcomes.matchesChoice("", ""));
    }

    @Test
    public void recognisesContinuePrompts()
    {
        assertTrue(DialogueOutcomes.isContinueText("<col=ffffff>Click here to continue</col>"));
        assertFalse(DialogueOutcomes.isContinueText("Continue the quest?"));
    }

    @Test
    public void describesRecordedChoiceWithoutChangingItsIdentity()
    {
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.widgetId = WidgetID.DIALOG_OPTION_GROUP_ID << 16;
        step.dialogueChoice = "Yes, please.";
        assertTrue(DialogueOutcomes.isDialogueChoice(step));
        assertEquals("Choose: Yes, please.", step.describe());
    }
}
