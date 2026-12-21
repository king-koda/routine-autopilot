package com.routineautopilot.recording;

import com.routineautopilot.interaction.SceneSelection;
import com.routineautopilot.interaction.DialogueKeyboard;
import com.routineautopilot.interaction.DialogueOutcomes;
import com.routineautopilot.interaction.InterfaceClosures;
import com.routineautopilot.interaction.InventoryActions;
import com.routineautopilot.interaction.InventorySnapshots;
import com.routineautopilot.interaction.MovementActions;
import com.routineautopilot.interaction.SceneTargetMatcher;
import com.routineautopilot.interaction.ShopWidgets;
import com.routineautopilot.interaction.SpellWidgets;
import com.routineautopilot.interaction.TeleportDiscontinuity;
import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.UUID;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.Tile;
import net.runelite.api.widgets.Widget;
import net.runelite.api.NPC;
import net.runelite.client.util.Text;

public class RoutineRecorder
{
    private Routine recording;
    private final List<PendingNpcRecording> pendingNpcs = new ArrayList<>();
    private final Map<RoutineStep, Long> stepOrder = new HashMap<>();
    private long nextSequence;
    private RoutineStep pendingWalk;
    private RoutineStep pendingDialogue;
    private String dialogueBeforeClick;
    private long pendingDialogueSequence;
    private long dialogueClickTime;
    private RoutineStep lastClickedStep;
    private long lastClickTime;
    private net.runelite.api.coords.WorldPoint lastClickLocation;
    private final TeleportDiscontinuity teleportMovement = new TeleportDiscontinuity();
    private net.runelite.api.coords.WorldPoint teleportOrigin;
    private long teleportJumpTime;
    private final java.util.Set<Integer> observedInterfaces = new java.util.HashSet<>();
    public boolean isRecording()
    {
        return recording != null;
    }

    public void start(Client client)
    {
        observedInterfaces.clear();
        pendingNpcs.clear();
        clearPendingDialogue();
        stepOrder.clear();
        nextSequence = 0;
        recording = new Routine();
        recording.id = UUID.randomUUID().toString();
        recording.startingInventory = InventorySnapshots.capture(client.getItemContainer(InventoryID.INV));
        recording.startingEquipment = InventorySnapshots.capture(client.getItemContainer(InventoryID.WORN));
    }

    public void resolveWalkDestination(Client client)
    {
        if (!isRecording() || pendingWalk == null)
        {
            return;
        }
        if (client.getLocalDestinationLocation() != null)
        {
            pendingWalk.location = new RoutePoint(net.runelite.api.coords.WorldPoint.fromLocal(
                client, client.getLocalDestinationLocation()));
        }
        pendingWalk = null;
    }

    void recordInventoryChange(Client client)
    {
        if (!isRecording())
        {
            return;
        }
        if (lastClickedStep != null)
        {
            lastClickedStep.inventoryAfter = InventorySnapshots.capture(client.getItemContainer(InventoryID.INV));
        }
    }

    public void recordClick(Client client, MenuOptionClicked event)
    {
        if (isRecording() && pendingDialogue != null)
        {
            observeDialogue(client);
            clearPendingDialogue();
        }
        if (!isRecording() || !StepClassifier.shouldRecord(event.getMenuAction()))
        {
            return;
        }
        cancelInterruptedNpcActions(event);
        if (InterfaceClosures.isCloseClick(event))
        {
            int group = InterfaceClosures.findOpenGroup(client, event);
            if (group >= 0)
            {
                recordCloseRequirement(group);
                return;
            }
        }
        RoutineStep step = new RoutineStep();
        step.type = StepClassifier.classify(event.getMenuAction());
        step.option = Text.removeTags(event.getMenuOption());
        step.target = Text.removeTags(event.getMenuTarget());
        step.menuAction = event.getMenuAction().name();
        step.targetId = event.getId();
        step.spellWidgetId = SpellWidgets.getSpellWidgetId(event);
        if (step.type == StepType.ITEM)
        {
            step.actionItemId = InventoryActions.getItemId(event);
        }
        step.inventory = InventorySnapshots.capture(client.getItemContainer(InventoryID.INV));
        Widget widget = event.getMenuEntry().getWidget();
        if (widget == null && step.type == StepType.WIDGET && event.getParam1() > 65535)
        {
            step.widgetId = event.getParam1();
            step.widgetIndex = event.getParam0();
            step.widgetItemId = ShopWidgets.getItemId(event);
        }
        if (widget != null)
        {
            step.widgetId = widget.getId();
            step.widgetIndex = widget.getIndex();
            step.widgetItemId = ShopWidgets.getItemId(event);
        }
        if (DialogueOutcomes.isDialogueChoice(step))
        {
            step.dialogueContinue = DialogueOutcomes.isContinue(event);
            if (!step.dialogueContinue)
            {
                step.dialogueChoice = DialogueOutcomes.clickedChoice(client, event);
            }
        }
        Tile selectedTile = SceneSelection.selectedTile(client);
        if (step.type == StepType.OBJECT || step.type == StepType.GROUND_ITEM)
        {
            step.location = SceneTargetMatcher.objectClickLocation(client, event);
        }
        if (step.type == StepType.NPC)
        {
            NPC npc = event.getMenuEntry().getNpc();
            if (npc == null)
            {
                npc = client.getTopLevelWorldView().npcs().byIndex(event.getId());
            }
            if (npc != null && npc.getWorldLocation() != null)
            {
                step.targetId = npc.getId();
                step.location = new RoutePoint(npc.getWorldLocation());
            }
        }
        if (step.location == null && selectedTile != null
            && (step.type == StepType.WALK || step.type == StepType.OBJECT || step.type == StepType.GROUND_ITEM))
        {
            step.location = new RoutePoint(selectedTile.getWorldLocation());
        }
        if (step.type == StepType.WALK && step.location != null)
        {
            step.route.add(step.location);
        }
        if (step.type == StepType.WALK && step.location == null)
        {
            pendingWalk = step;
        }
        if (DialogueOutcomes.isDialogueChoice(step) && (step.dialogueContinue || step.dialogueChoice != null))
        {
            String beforeClick = DialogueOutcomes.dialogueText(client);
            if (!beforeClick.isEmpty())
            {
                pendingDialogue = step;
                dialogueBeforeClick = beforeClick;
                pendingDialogueSequence = nextSequence++;
                dialogueClickTime = System.currentTimeMillis();
            }
        }
        else if (step.type == StepType.NPC)
        {
            NPC npc = SceneTargetMatcher.clickedNpc(client, event);
            if (npc == null || step.location == null)
            {
                return;
            }
            pendingNpcs.add(new PendingNpcRecording(step, nextSequence++, client, npc));
        }
        else
        {
            addRecordedStep(step);
        }
        lastClickedStep = step;
        lastClickTime = System.currentTimeMillis();
        lastClickLocation = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
        teleportMovement.reset();
        teleportJumpTime = 0;
        if (SpellWidgets.isTeleportStep(step))
        {
            teleportOrigin = lastClickLocation;
            teleportMovement.observe(client);
        }
    }

    public void recordDialogueKey(DialogueKeyboard.Selection selection)
    {
        if (!isRecording() || selection.previousDialogue == null || selection.previousDialogue.isEmpty())
        {
            return;
        }
        if (pendingDialogue != null && selection.previousDialogue.equals(dialogueBeforeClick))
        {
            return;
        }
        RoutineStep step = new RoutineStep();
        step.type = StepType.WIDGET;
        step.widgetId = selection.widgetId;
        step.menuAction = selection.isContinue ? "WIDGET_CONTINUE" : "CC_OP";
        step.option = selection.isContinue ? "Continue" : "Choose";
        step.dialogueChoice = selection.choice;
        step.dialogueContinue = selection.isContinue;
        pendingDialogue = step;
        dialogueBeforeClick = selection.previousDialogue;
        pendingDialogueSequence = nextSequence++;
        dialogueClickTime = System.currentTimeMillis();
        lastClickedStep = step;
        lastClickTime = dialogueClickTime;
    }

    public void observeDialogue(Client client)
    {
        if (!isRecording() || pendingDialogue == null)
        {
            return;
        }
        if (!dialogueBeforeClick.equals(DialogueOutcomes.dialogueText(client)))
        {
            insertRecordedStep(pendingDialogue, pendingDialogueSequence);
            clearPendingDialogue();
            return;
        }
        if (System.currentTimeMillis() - dialogueClickTime > 3000)
        {
            clearPendingDialogue();
        }
    }

    private void clearPendingDialogue()
    {
        pendingDialogue = null;
        dialogueBeforeClick = null;
        pendingDialogueSequence = -1;
        dialogueClickTime = 0;
    }

    public void onChatMessage(net.runelite.api.events.ChatMessage event)
    {
        confirmPendingNpcs(pending -> pending.confirmsMessage(event), -1);
    }

    public void onHitsplat(net.runelite.api.events.HitsplatApplied event)
    {
        confirmPendingNpcs(pending -> pending.confirmsHit(event), -1);
    }

    public void onInventoryChanged(Client client, net.runelite.api.ItemContainer inventory)
    {
        if (!isRecording())
        {
            return;
        }
        recordInventoryChange(client);
    }

    public void observeNpcTravel(Client client)
    {
        if (!isRecording() || client.getLocalPlayer() == null)
        {
            return;
        }
        net.runelite.api.coords.WorldPoint location = client.getLocalPlayer().getWorldLocation();
        confirmPendingNpcs(pending ->
        {
            if (!pending.confirmsTravel(location))
            {
                return false;
            }
            pending.step.resultLocation = new RoutePoint(location);
            return true;
        }, -1);
    }

    private void cancelInterruptedNpcActions(MenuOptionClicked event)
    {
        pendingNpcs.removeIf(pending -> pending.isExpired() || !pending.isAction("Attack")
            || (event.getMenuEntry().getNpc() != null
                && event.getMenuEntry().getNpc().getIndex() == pending.npcIndex));
    }

    private void confirmPendingNpcs(java.util.function.Predicate<PendingNpcRecording> isConfirmed, int widgetGroup)
    {
        if (!isRecording())
        {
            return;
        }
        Iterator<PendingNpcRecording> pendingIterator = pendingNpcs.iterator();
        while (pendingIterator.hasNext())
        {
            PendingNpcRecording pending = pendingIterator.next();
            if (pending.isExpired())
            {
                pendingIterator.remove();
                continue;
            }
            if (!isConfirmed.test(pending))
            {
                continue;
            }
            if (widgetGroup > 0)
            {
                pending.step.resultWidgetGroup = widgetGroup;
            }
            insertRecordedStep(pending.step, pending.sequence);
            pendingIterator.remove();
        }
    }

    private void addRecordedStep(RoutineStep step)
    {
        insertRecordedStep(step, nextSequence++);
    }

    private void insertRecordedStep(RoutineStep step, long sequence)
    {
        stepOrder.put(step, sequence);
        int index = 0;
        while (index < recording.steps.size() && stepOrder.get(recording.steps.get(index)) < sequence)
        {
            index++;
        }
        recording.steps.add(index, step);
    }

    public void observeClientTeleportMovement(Client client)
    {
        if (!isRecording() || !SpellWidgets.isTeleportStep(lastClickedStep) || lastClickedStep.resultLocation != null
            || teleportOrigin == null || System.currentTimeMillis() - lastClickTime > 15000)
        {
            return;
        }
        if (teleportMovement.observe(client))
        {
            teleportJumpTime = System.nanoTime();
        }
        if (teleportJumpTime == 0 || System.nanoTime() - teleportJumpTime > 1_500_000_000L
            || client.getLocalPlayer() == null)
        {
            return;
        }
        net.runelite.api.coords.WorldPoint location = client.getLocalPlayer().getWorldLocation();
        if (location != null && location.getPlane() == teleportOrigin.getPlane()
            && !location.equals(teleportOrigin) && location.distanceTo(teleportOrigin) <= 3)
        {
            lastClickedStep.resultLocation = new RoutePoint(location);
        }
    }

    public void recordTransitionDestination(Client client)
    {
        if (!isRecording() || lastClickedStep == null || (!MovementActions.isObjectTransition(lastClickedStep) && !SpellWidgets.isTeleportStep(lastClickedStep))
            || lastClickedStep.resultLocation != null || lastClickLocation == null || client.getLocalPlayer() == null
            || System.currentTimeMillis() - lastClickTime > 15000)
        {
            return;
        }
        net.runelite.api.coords.WorldPoint location = client.getLocalPlayer().getWorldLocation();
        if (location == null)
        {
            return;
        }
        if (location.getPlane() != lastClickLocation.getPlane() || location.distanceTo(lastClickLocation) > 8)
        {
            lastClickedStep.resultLocation = new RoutePoint(location);
        }
        lastClickLocation = location;
    }

    public void recordInterfaceOpened(net.runelite.api.events.WidgetLoaded event)
    {
        confirmPendingNpcs(pending -> pending.confirmsInterface(event), event.getGroupId());
        if (!isRecording() || lastClickedStep == null || lastClickedStep.type == StepType.NPC
            || System.currentTimeMillis() - lastClickTime > 3000 || lastClickedStep.resultWidgetGroup != -1)
        {
            return;
        }
        lastClickedStep.resultWidgetGroup = event.getGroupId();
    }

    public void recordInterfaceClosed(net.runelite.api.events.WidgetClosed event)
    {
        if (!isRecording() || !event.isUnload() || !InterfaceClosures.shouldRecord(event.getGroupId(), event.getModalMode()))
        {
            return;
        }
        recordCloseRequirement(event.getGroupId());
    }

    public void observeInterfaces(Client client)
    {
        if (!isRecording())
        {
            return;
        }
        int[] groups = {net.runelite.api.gameval.InterfaceID.SHOPMAIN,
            net.runelite.api.gameval.InterfaceID.BANKMAIN};
        for (int group : groups)
        {
            if (InterfaceClosures.isOpen(client, group))
            {
                observedInterfaces.add(group);
            }
            else if (observedInterfaces.remove(group))
            {
                recordCloseRequirement(group);
            }
        }
    }

    private void recordCloseRequirement(int group)
    {
        if (!recording.steps.isEmpty())
        {
            RoutineStep previous = recording.steps.get(recording.steps.size() - 1);
            if (previous.type == StepType.CLOSE_INTERFACE && previous.interfaceGroupId == group)
            {
                return;
            }
        }
        RoutineStep step = new RoutineStep();
        step.type = StepType.CLOSE_INTERFACE;
        step.interfaceGroupId = group;
        step.target = InterfaceClosures.nameOf(group);
        addRecordedStep(step);
        lastClickedStep = null;
    }

    public Routine stop()
    {
        Routine completed = recording;
        clearPendingDialogue();
        pendingNpcs.clear();
        stepOrder.clear();
        recording = null;
        pendingWalk = null;
        lastClickedStep = null;
        observedInterfaces.clear();
        return completed;
    }
}
