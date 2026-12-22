package com.routineautopilot.recording;

import com.routineautopilot.interaction.SceneTransitionObservation;
import com.routineautopilot.interaction.WorldHopObservation;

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
    private static final long STEP_SEQUENCE_INTERVAL = 1_000_000L;
    private volatile Routine recording;
    private volatile boolean isPaused;
    private volatile List<RoutineStep> previewSteps = java.util.Collections.emptyList();
    private final List<PendingNpcRecording> pendingNpcs = new ArrayList<>();
    private final Map<RoutineStep, Long> stepOrder = new HashMap<>();
    private long nextSequence;
    private int lastObservedWorld;
    private RoutineStep pendingWalk;
    private RoutineStep pendingDialogue;
    private String dialogueBeforeClick;
    private long pendingDialogueSequence;
    private long dialogueClickTime;
    private volatile RoutineStep lastClickedStep;
    private volatile long lastClickTime;
    private net.runelite.api.coords.WorldPoint lastClickLocation;
    private final TeleportDiscontinuity teleportMovement = new TeleportDiscontinuity();
    private final SceneTransitionObservation sceneTransition = new SceneTransitionObservation();
    private net.runelite.api.coords.WorldPoint teleportOrigin;
    private long teleportJumpTime;
    private final java.util.Set<Integer> observedInterfaces = new java.util.HashSet<>();
    public boolean isRecording()
    {
        return recording != null;
    }

    public boolean isPaused()
    {
        return isPaused;
    }

    private boolean isCapturing()
    {
        return isRecording() && !isPaused;
    }

    public Routine getDraft()
    {
        return isPaused ? recording : null;
    }

    public List<RoutineStep> getPreviewSteps()
    {
        return previewSteps;
    }

    public RoutineStep getRecentClick()
    {
        if (!isCapturing() || System.currentTimeMillis() - lastClickTime > 3000)
        {
            return null;
        }
        return lastClickedStep;
    }

    public boolean isRecorded(RoutineStep step)
    {
        return step != null && previewSteps.contains(step);
    }

    public Routine getPreview()
    {
        Routine current = recording;
        if (current == null || isPaused)
        {
            return current;
        }
        Routine preview = new Routine();
        preview.id = current.id;
        preview.name = "Recording";
        preview.isSubroutine = current.isSubroutine;
        preview.startingInventory = current.startingInventory;
        preview.startingEquipment = current.startingEquipment;
        preview.steps = new ArrayList<>(previewSteps);
        return preview;
    }

    public void pause()
    {
        if (!isCapturing())
        {
            return;
        }
        isPaused = true;
        clearPendingCapture();
        publishPreview();
    }

    public void resume()
    {
        if (recording != null)
        {
            resumeAt(recording.steps.size());
        }
    }

    public void resumeAt(int insertionIndex)
    {
        if (!isRecording() || !isPaused || insertionIndex < 0 || insertionIndex > recording.steps.size())
        {
            return;
        }
        stepOrder.clear();
        long sequence = 0;
        for (RoutineStep step : recording.steps)
        {
            stepOrder.put(step, sequence);
            sequence += STEP_SEQUENCE_INTERVAL;
        }
        nextSequence = insertionIndex * STEP_SEQUENCE_INTERVAL - STEP_SEQUENCE_INTERVAL / 2;
        publishPreview();
        isPaused = false;
    }

    private void clearPendingCapture()
    {
        sceneTransition.start(false);
        clearPendingDialogue();
        pendingNpcs.clear();
        pendingWalk = null;
        lastClickedStep = null;
        lastClickLocation = null;
        teleportOrigin = null;
        teleportJumpTime = 0;
        teleportMovement.reset();
        observedInterfaces.clear();
    }

    private void publishPreview()
    {
        previewSteps = new ArrayList<>(recording.steps);
    }

    public void start(Client client)
    {
        start(client, false);
    }

    public void start(Client client, boolean isSubroutine)
    {
        lastObservedWorld = client.getGameState() == net.runelite.api.GameState.LOGGED_IN ? client.getWorld() : 0;
        observedInterfaces.clear();
        pendingNpcs.clear();
        clearPendingDialogue();
        stepOrder.clear();
        nextSequence = 0;
        isPaused = false;
        previewSteps = java.util.Collections.emptyList();
        recording = new Routine();
        recording.id = UUID.randomUUID().toString();
        recording.isSubroutine = isSubroutine;
        recording.startingInventory = InventorySnapshots.capture(client.getItemContainer(InventoryID.INV));
        recording.startingEquipment = InventorySnapshots.capture(client.getItemContainer(InventoryID.WORN));
    }

    public void resolveWalkDestination(Client client)
    {
        if (!isCapturing() || pendingWalk == null)
        {
            return;
        }
        if (client.getLocalDestinationLocation() != null)
        {
            pendingWalk.location = new RoutePoint(net.runelite.api.coords.WorldPoint.fromLocal(
                client, client.getLocalDestinationLocation()));
            pendingWalk.route.add(pendingWalk.location);
        }
        pendingWalk = null;
    }

    void recordInventoryChange(Client client)
    {
        if (!isCapturing())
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
        if (isCapturing() && pendingDialogue != null)
        {
            observeDialogue(client);
            clearPendingDialogue();
        }
        if (!isCapturing() || !StepClassifier.shouldRecord(event.getMenuAction()))
        {
            return;
        }
        if (WorldHopObservation.isWorldSwitcherWidget(event.getParam1()))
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
        sceneTransition.start(MovementActions.isSceneEntrance(step));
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
        if (!isCapturing() || selection.previousDialogue == null || selection.previousDialogue.isEmpty())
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
        if (!isCapturing() || pendingDialogue == null)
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
        if (!isCapturing())
        {
            return;
        }
        recordInventoryChange(client);
    }

    public void observeNpcTravel(Client client)
    {
        if (!isCapturing() || client.getLocalPlayer() == null)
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
        if (!isCapturing())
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

    public void recordInventorySetup(String setupName)
    {
        if (!isCapturing() || setupName == null || setupName.trim().isEmpty())
        {
            return;
        }
        RoutineStep step = new RoutineStep();
        step.type = StepType.LOAD_SETUP;
        step.inventorySetupName = setupName;
        addRecordedStep(step);
    }

    public void observeWorld(Client client)
    {
        if (!isRecording() || client.getGameState() != net.runelite.api.GameState.LOGGED_IN)
        {
            return;
        }
        int currentWorld = client.getWorld();
        if (currentWorld <= 0)
        {
            return;
        }
        boolean isNewWorld = lastObservedWorld > 0 && currentWorld != lastObservedWorld;
        lastObservedWorld = currentWorld;
        if (!isNewWorld || isPaused)
        {
            return;
        }
        clearPendingCapture();
        RoutineStep step = new RoutineStep();
        step.type = StepType.WORLD_HOP;
        step.targetWorld = currentWorld;
        addRecordedStep(step);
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
        publishPreview();
    }

    public void observeClientTeleportMovement(Client client)
    {
        if (!isCapturing() || !SpellWidgets.isTeleportStep(lastClickedStep) || lastClickedStep.resultLocation != null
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

    public void observeSceneState(net.runelite.api.GameState state)
    {
        if (isCapturing())
        {
            sceneTransition.observe(state);
        }
    }

    public void recordTransitionDestination(Client client)
    {
        if (!isCapturing() || lastClickedStep == null || (!MovementActions.isObjectTransition(lastClickedStep) && !SpellWidgets.isTeleportStep(lastClickedStep))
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
        if (client.getGameState() != net.runelite.api.GameState.LOGGED_IN)
        {
            return;
        }
        if (sceneTransition.isComplete() || location.getPlane() != lastClickLocation.getPlane()
            || location.distanceTo(lastClickLocation) > 8)
        {
            lastClickedStep.resultLocation = new RoutePoint(location);
        }
        lastClickLocation = location;
    }

    public void recordInterfaceOpened(net.runelite.api.events.WidgetLoaded event)
    {
        confirmPendingNpcs(pending -> pending.confirmsInterface(event), event.getGroupId());
        if (!isCapturing() || lastClickedStep == null || lastClickedStep.type == StepType.NPC
            || System.currentTimeMillis() - lastClickTime > 3000 || lastClickedStep.resultWidgetGroup != -1)
        {
            return;
        }
        lastClickedStep.resultWidgetGroup = event.getGroupId();
    }

    public void recordInterfaceClosed(net.runelite.api.events.WidgetClosed event)
    {
        if (!isCapturing() || !event.isUnload() || !InterfaceClosures.shouldRecord(event.getGroupId(), event.getModalMode()))
        {
            return;
        }
        recordCloseRequirement(event.getGroupId());
    }

    public void observeInterfaces(Client client)
    {
        if (!isCapturing())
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
        sceneTransition.start(false);
        Routine completed = recording;
        clearPendingDialogue();
        pendingNpcs.clear();
        stepOrder.clear();
        recording = null;
        isPaused = false;
        previewSteps = java.util.Collections.emptyList();
        pendingWalk = null;
        lastClickedStep = null;
        observedInterfaces.clear();
        return completed;
    }
}
