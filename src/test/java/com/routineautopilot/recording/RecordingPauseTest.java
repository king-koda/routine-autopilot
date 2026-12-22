package com.routineautopilot.recording;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import java.lang.reflect.Proxy;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;
import static org.junit.Assert.*;

public class RecordingPauseTest
{
    @Test
    public void routineRecordingPreservesItsTypeThroughPauseEditResumeAndSave()
    {
        verifyRecordingLifecycle(false);
    }

    @Test
    public void subroutineRecordingPreservesItsTypeThroughPauseEditResumeAndSave()
    {
        verifyRecordingLifecycle(true);
    }

    private void verifyRecordingLifecycle(boolean isSubroutine)
    {
        RoutineRecorder recorder = new RoutineRecorder();
        recorder.start(client(), isSubroutine);
        recorder.recordInventorySetup("First setup");

        Routine preview = recorder.getPreview();
        assertEquals(isSubroutine, preview.isSubroutine);
        assertEquals(1, preview.steps.size());
        assertNull(recorder.getDraft());

        recorder.pause();
        Routine draft = recorder.getDraft();
        assertEquals(isSubroutine, draft.isSubroutine);
        assertEquals(preview.id, draft.id);
        draft.steps.get(0).customName = "Edited step";
        recorder.resume();
        recorder.recordInventorySetup("Second setup");

        Routine saved = recorder.stop();
        assertEquals(isSubroutine, saved.isSubroutine);
        assertEquals("Edited step", saved.steps.get(0).customName);
        assertEquals("Second setup", saved.steps.get(1).inventorySetupName);
        assertFalse(recorder.isRecording());
    }

    @Test
    public void recordingFeedbackDistinguishesPendingAndConfirmedClicks()
    {
        Client client = client();
        RoutineRecorder recorder = new RoutineRecorder();
        recorder.start(client);
        recorder.recordClick(client, tradeClick());

        RoutineStep clickedStep = recorder.getRecentClick();
        assertNotNull(clickedStep);
        assertFalse(recorder.isRecorded(clickedStep));

        recorder.recordInterfaceOpened(shopOpened());
        assertTrue(recorder.isRecorded(clickedStep));

        recorder.pause();
        assertNull(recorder.getRecentClick());
    }

    @Test
    public void pausedRecordingIgnoresClicksAndPendingNpcConfirmations()
    {
        Client client = client();
        RoutineRecorder recorder = new RoutineRecorder();
        recorder.start(client);
        recorder.recordClick(client, tradeClick());

        recorder.pause();
        recorder.recordClick(client, tradeClick());
        recorder.recordInterfaceOpened(shopOpened());

        assertTrue(recorder.isRecording());
        assertTrue(recorder.isPaused());
        assertTrue(recorder.getDraft().steps.isEmpty());
        assertTrue(recorder.stop().steps.isEmpty());
    }

    @Test
    public void resumedRecordingInsertsBetweenEditedSteps()
    {
        Client client = client();
        RoutineRecorder recorder = new RoutineRecorder();
        recorder.start(client);
        recorder.pause();
        Routine draft = recorder.getDraft();
        RoutineStep first = new RoutineStep();
        first.type = StepType.WALK;
        RoutineStep last = new RoutineStep();
        last.type = StepType.OBJECT;
        draft.steps.add(first);
        draft.steps.add(last);

        recorder.resumeAt(1);
        recorder.recordClick(client, tradeClick());
        recorder.recordInterfaceOpened(shopOpened());

        assertFalse(recorder.isPaused());
        assertEquals(3, recorder.getPreviewSteps().size());
        Routine result = recorder.stop();
        assertSame(first, result.steps.get(0));
        assertEquals("Trade", result.steps.get(1).option);
        assertSame(last, result.steps.get(2));
    }

    private Client client()
    {
        return (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, arguments) -> null);
    }

    private MenuOptionClicked tradeClick()
    {
        NPC npc = (NPC) Proxy.newProxyInstance(NPC.class.getClassLoader(), new Class<?>[]{NPC.class},
            (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getId": return 123;
                    case "getIndex": return 7;
                    case "getWorldLocation": return new WorldPoint(3200, 3200, 0);
                    default: return null;
                }
            });
        MenuEntry entry = (MenuEntry) Proxy.newProxyInstance(MenuEntry.class.getClassLoader(),
            new Class<?>[]{MenuEntry.class}, (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getType": return MenuAction.NPC_FIRST_OPTION;
                    case "getOption": return "Trade";
                    case "getTarget": return "Shop keeper";
                    case "getIdentifier": return 7;
                    case "getParam0":
                    case "getParam1": return 0;
                    case "getNpc": return npc;
                    default: return null;
                }
            });
        return new MenuOptionClicked(entry);
    }

    private WidgetLoaded shopOpened()
    {
        WidgetLoaded event = new WidgetLoaded();
        event.setGroupId(InterfaceID.SHOPMAIN);
        return event;
    }
}
