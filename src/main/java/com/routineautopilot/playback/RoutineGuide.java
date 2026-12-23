package com.routineautopilot.playback;

import com.routineautopilot.interaction.WorldHopObservation;

import com.routineautopilot.interaction.SceneSelection;
import com.routineautopilot.conditions.ConditionEvaluator;
import com.routineautopilot.conditions.ConditionEvents;
import com.routineautopilot.interaction.ActionText;
import com.routineautopilot.interaction.DialogueKeyboard;
import com.routineautopilot.interaction.DialogueOutcomes;
import com.routineautopilot.interaction.InterfaceClosures;
import com.routineautopilot.interaction.InventoryActions;
import com.routineautopilot.interaction.ItemInteractionOutcomes;
import com.routineautopilot.interaction.SceneTargetMatcher;
import com.routineautopilot.interaction.ShopWidgets;
import com.routineautopilot.interaction.SpellWidgets;
import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.recording.StepClassifier;
import com.routineautopilot.routing.RouteResynchronizer;
import com.routineautopilot.slayer.SlayerTaskWait;

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.util.Text;

public class RoutineGuide
{
    private final WorldHopObservation worldHop = new WorldHopObservation();
    private final RoutineTimers timers = new RoutineTimers();
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(RoutineGuide.class);
    private final java.util.function.IntSupplier walkingClickTolerance;
    private final ConditionEvents conditionEvents;
    private final java.util.function.BooleanSupplier teleportDiagnostics;
    private WorldPoint lastLoggedTeleportLocation;

    public RoutineGuide()
    {
        this(() -> 5);
    }

    public RoutineGuide(java.util.function.IntSupplier walkingClickTolerance)
    {
        this(walkingClickTolerance, new ConditionEvents());
    }

    public RoutineGuide(java.util.function.IntSupplier walkingClickTolerance, ConditionEvents conditionEvents)
    {
        this(walkingClickTolerance, conditionEvents, () -> false);
    }

    public RoutineGuide(java.util.function.IntSupplier walkingClickTolerance, ConditionEvents conditionEvents,
        java.util.function.BooleanSupplier teleportDiagnostics)
    {
        this.walkingClickTolerance = walkingClickTolerance;
        this.conditionEvents = conditionEvents;
        this.teleportDiagnostics = teleportDiagnostics;
    }
    private Routine routine;
    private final java.util.Deque<SubroutineFrame> subroutineFrames = new java.util.ArrayDeque<>();
    private java.util.function.Function<String, Routine> findSubroutine = id -> null;

    private static class SubroutineFrame
    {
        final Routine parent;
        final int returnIndex;

        SubroutineFrame(Routine parent, int returnIndex)
        {
            this.parent = parent;
            this.returnIndex = returnIndex;
        }
    }

    public void setSubroutineLookup(java.util.function.Function<String, Routine> findSubroutine)
    {
        this.findSubroutine = findSubroutine;
    }
    private int stepIndex;
    private final ActionConfirmation confirmation = new ActionConfirmation();
    private final SlayerTaskWait slayerTaskWait = new SlayerTaskWait();
    private final NpcKillCounter npcKillCounter = new NpcKillCounter();
    private int slayerRemaining = -1;
    private int pendingStepIndex = -1;
    private int pendingCloseGroup = -1;
    private WorldPoint lastLocation;
    private boolean shouldCheckNearbyRoute;
    private boolean isHoldingNavigatedControlStep;
    private volatile boolean isConditionEditorOpen;
    private boolean strictWalkClicked;
    private boolean pendingStrictWalkClick;
    private WorldPoint previousWalkDestination;
    private int preparedStepIndex = -1;
    private long waitElapsedNanos;
    private long lastWaitTickNanos;
    private String conditionStatus;
    private String lastBranchDecision;
    private final java.util.Map<RoutineStep, Integer> completedLoopPasses = new java.util.IdentityHashMap<>();
    private int routinePass = 1;

    public int getRoutinePass()
    {
        return routinePass;
    }

    public java.util.List<LoopProgress> getActiveLoopProgress()
    {
        java.util.List<LoopProgress> loops = new java.util.ArrayList<>();
        if (routine == null || stepIndex < 0)
        {
            return loops;
        }
        for (int endIndex = stepIndex; endIndex < routine.steps.size(); endIndex++)
        {
            RoutineStep marker = routine.steps.get(endIndex);
            int startIndex = endIndex - marker.loopBackSteps;
            if (marker.type != StepType.LOOP || marker.loopBackSteps < 1
                || startIndex < 0 || startIndex > stepIndex)
            {
                continue;
            }
            loops.add(new LoopProgress(startIndex, endIndex,
                completedLoopPasses.getOrDefault(marker, 0) + 1, marker.loopIterations));
        }
        return loops;
    }

    public void start(Routine routine)
    {
        start(routine, true);
    }

    private void start(Routine routine, boolean shouldResetTimers)
    {
        if (shouldResetTimers)
        {
            timers.clear();
        }
        timers.register(routine);
        subroutineFrames.clear();
        isHoldingNavigatedControlStep = false;
        lastBranchDecision = null;
        completedLoopPasses.clear();
        routinePass = 1;
        this.routine = routine;
        stepIndex = 0;
        lastLocation = null;
        shouldCheckNearbyRoute = true;
        clearConfirmation();
    }

    public void startFrom(Routine routine, int index)
    {
        start(routine);
        stepIndex = Math.max(0, Math.min(index, routine.steps.size()));
        shouldCheckNearbyRoute = false;
    }

    public void stop()
    {
        timers.clear();
        subroutineFrames.clear();
        isConditionEditorOpen = false;
        isHoldingNavigatedControlStep = false;
        lastBranchDecision = null;
        completedLoopPasses.clear();
        routine = null;
        stepIndex = 0;
        lastLocation = null;
        shouldCheckNearbyRoute = false;
        clearConfirmation();
    }

    public RoutineTimers getTimers()
    {
        return timers;
    }

    private ConditionEvaluator.Result evaluateCondition(com.routineautopilot.model.RoutineCondition condition, Client client)
    {
        return ConditionEvaluator.evaluate(condition, client, conditionEvents, timers);
    }

    public Routine getRoutine()
    {
        return routine;
    }

    public int getStepIndex()
    {
        return stepIndex;
    }

    public RoutineStep getCurrentStep()
    {
        if (routine == null || stepIndex >= routine.steps.size())
        {
            return null;
        }
        return routine.steps.get(stepIndex);
    }

    public UpcomingRoute getUpcomingRoute()
    {
        return UpcomingRoute.from(routine, stepIndex);
    }

    public boolean isWaitingForAction()
    {
        return confirmation.isWaiting();
    }

    public boolean prepareCurrentStep(Client client)
    {
        if (isConditionEditorOpen)
        {
            return false;
        }
        if (isHoldingNavigatedControlStep)
        {
            RoutineStep selected = getCurrentStep();
            if (selected != null && selected.type == StepType.IF_CONDITION)
            {
                ConditionEvaluator.Result result = evaluateCondition(selected.condition, client);
                int endIndex = com.routineautopilot.model.ConditionalBlocks.matchingEnd(routine.steps, stepIndex);
                if (result == ConditionEvaluator.Result.TRUE && endIndex >= 0)
                {
                    conditionStatus = "IF matches · Next enters block";
                }
                else if (result == ConditionEvaluator.Result.FALSE && endIndex >= 0)
                {
                    conditionStatus = "IF does not match · Next skips to step " + (endIndex + 2);
                }
                else
                {
                    conditionStatus = "IF unavailable · Check condition";
                }
                return false;
            }
            conditionStatus = "Selected control step · Next to continue";
            return false;
        }
        returnFromCompletedSubroutines();
        if (routine != null && getCurrentStep() == null && routine.isLooping && !routine.steps.isEmpty())
        {
            int nextPass = routinePass + 1;
            start(routine, false);
            shouldCheckNearbyRoute = false;
            routinePass = nextPass;
        }
        int remainingTransitions = routine == null ? 0 : 10000;
        while (remainingTransitions-- > 0)
        {
            returnFromCompletedSubroutines();
            if (getCurrentStep() == null)
            {
                return false;
            }
            RoutineStep step = getCurrentStep();
            if (step.type == StepType.IF_CONDITION)
            {
                int endIndex = com.routineautopilot.model.ConditionalBlocks.matchingEnd(routine.steps, stepIndex);
                if (endIndex < 0)
                {
                    conditionStatus = "Missing End IF";
                    return false;
                }
                ConditionEvaluator.Result result = evaluateCondition(step.condition, client);
                if (result == ConditionEvaluator.Result.UNKNOWN)
                {
                    conditionStatus = "Condition unavailable";
                    return false;
                }
                if (step.requiresManualResolution)
                {
                    conditionStatus = "Resolve IF manually";
                    return false;
                }
                if (result == ConditionEvaluator.Result.FALSE)
                {
                    lastBranchDecision = "IF at step " + (stepIndex + 1) + " did not match; skipped to step " + (endIndex + 2);
                    clearConfirmation();
                    stepIndex = endIndex + 1;
                }
                else
                {
                    next();
                }
                continue;
            }
            if (step.type == StepType.END_IF)
            {
                next();
                continue;
            }
            if (step.type == StepType.BRANCH_CONDITION)
            {
                ConditionEvaluator.Result result = evaluateCondition(step.condition, client);
                conditionStatus = result == ConditionEvaluator.Result.UNKNOWN ? "Condition unavailable" : "Checking condition";
                if (result == ConditionEvaluator.Result.UNKNOWN || step.requiresManualResolution)
                {
                    return false;
                }
                int stepsToAdvance = result == ConditionEvaluator.Result.TRUE ? 1 : 1 + Math.max(0, step.skipWhenFalse);
                for (int index = 0; index < stepsToAdvance && getCurrentStep() != null; index++)
                {
                    next();
                }
                continue;
            }
            if (step.type == StepType.WAIT_CONDITION)
            {
                ConditionEvaluator.Result result = evaluateCondition(step.condition, client);
                conditionStatus = result == ConditionEvaluator.Result.UNKNOWN ? "Condition unavailable" : "Waiting for condition";
                if (result != ConditionEvaluator.Result.TRUE || step.requiresManualResolution)
                {
                    preparedStepIndex = stepIndex;
                    return false;
                }
                next();
                continue;
            }
            if (preparedStepIndex != stepIndex && step.condition != null)
            {
                ConditionEvaluator.Result result = evaluateCondition(step.condition, client);
                if (result == ConditionEvaluator.Result.UNKNOWN)
                {
                    conditionStatus = "Condition unavailable";
                    return false;
                }
                if (result == ConditionEvaluator.Result.FALSE)
                {
                    lastBranchDecision = "Condition at step " + (stepIndex + 1) + " did not match; step skipped";
                    next();
                    continue;
                }
            }
            preparedStepIndex = stepIndex;
            if (step.type == StepType.TIMER_ACTION)
            {
                if (step.requiresManualResolution || !timers.apply(step.timerId, step.timerAction))
                {
                    conditionStatus = "Select a valid timer and action";
                    return false;
                }
                next();
                continue;
            }
            if (step.type == StepType.WORLD_HOP)
            {
                if (!step.requiresManualResolution && client != null
                    && worldHop.observe(client.getGameState(), client.getWorld(), step.targetWorld))
                {
                    next();
                    continue;
                }
                conditionStatus = step.targetWorld > 0 ? "Waiting for world " + step.targetWorld : "Waiting for a different world";
                return true;
            }
            if (step.type == StepType.SUBROUTINE_LINK)
            {
                if (!enterLinkedSubroutine(step))
                {
                    return false;
                }
                continue;
            }
            if (step.type == StepType.LOOP)
            {
                if (step.requiresManualResolution)
                {
                    return false;
                }
                advanceLoop(step);
                continue;
            }
            if (step.type == StepType.WAIT_SECONDS)
            {
                updateWaitTimer(client);
                conditionStatus = "Waiting: " + getWaitSecondsRemaining() + "s";
                if (getWaitSecondsRemaining() > 0 || step.requiresManualResolution)
                {
                    return false;
                }
                next();
                continue;
            }
            conditionStatus = null;
            return true;
        }
        return false;
    }

    private boolean enterLinkedSubroutine(RoutineStep step)
    {
        Routine linked = step.linkedSubroutineId == null ? null : findSubroutine.apply(step.linkedSubroutineId);
        if (linked == null || !linked.isSubroutine)
        {
            conditionStatus = "Linked subroutine is missing";
            return false;
        }
        if (java.util.Objects.equals(routine.id, linked.id) || subroutineFrames.stream()
            .anyMatch(frame -> java.util.Objects.equals(frame.parent.id, linked.id)))
        {
            conditionStatus = "Circular subroutine link";
            return false;
        }
        subroutineFrames.push(new SubroutineFrame(routine, stepIndex + 1));
        routine = linked;
        timers.register(routine);
        stepIndex = 0;
        clearConfirmation();
        return true;
    }

    private void returnFromCompletedSubroutines()
    {
        while (routine != null && getCurrentStep() == null && !subroutineFrames.isEmpty())
        {
            SubroutineFrame frame = subroutineFrames.pop();
            routine = frame.parent;
            timers.register(routine);
            stepIndex = frame.returnIndex;
            clearConfirmation();
        }
    }

    private void advanceLoop(RoutineStep step)
    {
        int completedPasses = completedLoopPasses.getOrDefault(step, 0) + 1;
        if (step.loopIterations > 0 && completedPasses >= step.loopIterations)
        {
            completedLoopPasses.remove(step);
            next();
            return;
        }
        if (step.loopBackSteps < 1 || step.loopBackSteps > stepIndex)
        {
            completedLoopPasses.remove(step);
            next();
            return;
        }
        completedLoopPasses.put(step, completedPasses);
        int destinationIndex = stepIndex - step.loopBackSteps;
        clearConfirmation();
        stepIndex = destinationIndex;
        lastLocation = null;
        shouldCheckNearbyRoute = false;
    }

    public void pauseWait()
    {
        lastWaitTickNanos = 0;
    }

    private boolean canObserveCurrentStep()
    {
        RoutineStep step = getCurrentStep();
        return !isConditionEditorOpen && !isHoldingNavigatedControlStep && step != null && step.type != StepType.WAIT_CONDITION && step.type != StepType.WAIT_SECONDS
            && step.type != StepType.WORLD_HOP
            && step.type != StepType.BRANCH_CONDITION && step.type != StepType.LOOP
            && step.type != StepType.IF_CONDITION && step.type != StepType.END_IF
            && (step.condition == null || preparedStepIndex == stepIndex);
    }

    private void updateWaitTimer(Client client)
    {
        if (client.getGameState() != net.runelite.api.GameState.LOGGED_IN)
        {
            lastWaitTickNanos = 0;
            return;
        }
        long now = System.nanoTime();
        if (lastWaitTickNanos != 0)
        {
            waitElapsedNanos += now - lastWaitTickNanos;
        }
        lastWaitTickNanos = now;
    }

    int getWaitSecondsRemaining()
    {
        RoutineStep step = getCurrentStep();
        if (step == null || step.type != StepType.WAIT_SECONDS)
        {
            return 0;
        }
        long remaining = Math.max(0, Math.max(0, step.waitSeconds) * 1_000_000_000L - waitElapsedNanos);
        return (int) ((remaining + 999_999_999L) / 1_000_000_000L);
    }

    public String getConditionStatus()
    {
        return conditionStatus;
    }

    public void setConditionEditorOpen(boolean isOpen)
    {
        isConditionEditorOpen = isOpen;
    }

    public String getLastBranchDecision()
    {
        return lastBranchDecision;
    }

    public void confirmAction()
    {
        if (isConditionEditorOpen)
        {
            return;
        }
        if (isManualStep())
        {
            clearConfirmation();
            return;
        }
        if (confirmation.isWaiting() && pendingStepIndex >= 0 && !routine.steps.get(pendingStepIndex).requiresManualResolution)
        {
            lastBranchDecision = null;
            stepIndex = pendingStepIndex + 1;
        }
        clearConfirmation();
    }

    public boolean isManualStep()
    {
        RoutineStep step = getCurrentStep();
        return step != null && step.requiresManualResolution;
    }

    public void advanceAutomatically()
    {
        if (!isManualStep())
        {
            next();
        }
    }

    public void onChatMessage(net.runelite.api.events.ChatMessage event)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        if (confirmation.confirmsNpcMessage(event))
        {
            confirmAction();
        }
    }

    public void onHitsplat(net.runelite.api.events.HitsplatApplied event)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        npcKillCounter.onHit(getCurrentStep(), event);
        if (confirmation.confirmsHit(event))
        {
            confirmAction();
        }
    }

    public void onActorDeath(net.runelite.api.events.ActorDeath event)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        if (isManualStep())
        {
            return;
        }
        if (npcKillCounter.onDeath(getCurrentStep(), event))
        {
            advanceAutomatically();
            return;
        }
        if (confirmation.confirmsNpcDeath(event))
        {
            confirmAction();
        }
    }

    public void onWidgetLoaded(net.runelite.api.events.WidgetLoaded event)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        if (confirmation.confirmsWidget(event))
        {
            confirmAction();
        }
    }

    public void onInterfaceClosed(net.runelite.api.events.WidgetClosed event)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        RoutineStep step = getCurrentStep();
        if (step != null && step.type == StepType.CLOSE_INTERFACE && event.isUnload()
            && step.interfaceGroupId == event.getGroupId())
        {
            advanceAutomatically();
        }
    }

    public void checkSelection(Client client)
    {
        if (isManualStep())
        {
            return;
        }
        RoutineStep current = getCurrentStep();
        if (current != null && (current.type == StepType.WAIT_SLAYER
            || (current.type == StepType.KILL_NPCS && current.useSlayerRemaining)))
        {
            if (client.getGameState() == net.runelite.api.GameState.LOGGED_IN)
            {
                slayerRemaining = client.getVarpValue(net.runelite.api.gameval.VarPlayerID.SLAYER_COUNT);
            }
            if (client.getGameState() == net.runelite.api.GameState.LOGGED_IN && slayerTaskWait.observe(
                slayerRemaining,
                client.getVarpValue(net.runelite.api.gameval.VarPlayerID.SLAYER_TARGET),
                client.getVarbitValue(net.runelite.api.gameval.VarbitID.SLAYER_TASKS_COMPLETED),
                client.getVarbitValue(net.runelite.api.gameval.VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED)))
            {
                advanceAutomatically();
            }
            return;
        }
        if (confirmation.confirmsOpenedInterface() || confirmation.confirmsSelection(client) || confirmation.confirmsWidgetSelection()
            || confirmation.confirmsDialogueAdvance())
        {
            confirmAction();
        }
    }

    public void checkClosedInterface(Client client)
    {
        RoutineStep step = getCurrentStep();
        if (isHoldingNavigatedControlStep || step == null || step.requiresManualResolution)
        {
            return;
        }
        int group = step.type == StepType.CLOSE_INTERFACE ? step.interfaceGroupId : pendingCloseGroup;
        if (group < 0 && InterfaceClosures.isLegacyCloseStep(step) && step.widgetId > 65535)
        {
            group = step.widgetId >>> 16;
        }
        if (group >= 0 && !InterfaceClosures.isOpen(client, group))
        {
            advanceAutomatically();
        }
    }

    public void onObjectDespawned(net.runelite.api.TileObject object)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        if (confirmation.confirmsObjectChange(object))
        {
            confirmAction();
        }
    }

    public void onInventoryChanged(net.runelite.api.ItemContainer inventory)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        if (confirmation.confirmsInventory(inventory))
        {
            confirmAction();
        }
    }

    public void onEquipmentChanged(net.runelite.api.ItemContainer equipment)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        if (confirmation.confirmsEquipment(equipment))
        {
            confirmAction();
        }
    }

    private void clearConfirmation()
    {
        worldHop.reset();
        slayerTaskWait.reset();
        npcKillCounter.reset();
        slayerRemaining = -1;
        confirmation.clear();
        lastLoggedTeleportLocation = null;
        pendingStepIndex = -1;
        pendingCloseGroup = -1;
        strictWalkClicked = false;
        pendingStrictWalkClick = false;
        previousWalkDestination = null;
        preparedStepIndex = -1;
        waitElapsedNanos = 0;
        lastWaitTickNanos = 0;
        conditionStatus = null;
    }

    void next()
    {
        isHoldingNavigatedControlStep = false;
        clearConfirmation();
        if (getCurrentStep() != null)
        {
            stepIndex++;
        }
    }

    public void skipCurrent()
    {
        if (isConditionEditorOpen)
        {
            return;
        }
        if (isHoldingNavigatedControlStep)
        {
            isHoldingNavigatedControlStep = false;
            conditionStatus = null;
            return;
        }
        if (isManualStep())
        {
            next();
            return;
        }
        if (confirmation.isWaiting())
        {
            confirmAction();
            return;
        }
        RoutineStep step = getCurrentStep();
        if (step != null && step.type == StepType.WALK)
        {
            while (getCurrentStep() != null && getCurrentStep().type == StepType.WALK
                && !getCurrentStep().requiresManualResolution)
            {
                if (getCurrentStep().condition != null)
                {
                    break;
                }
                next();
            }
            return;
        }
        next();
    }

    public void previous()
    {
        if (isConditionEditorOpen)
        {
            return;
        }
        lastBranchDecision = null;
        completedLoopPasses.clear();
        clearConfirmation();
        if (stepIndex > 0)
        {
            stepIndex--;
        }
        lastLocation = null;
        shouldCheckNearbyRoute = false;
        holdNavigatedControlStep();
    }

    public void navigateToStep(int index)
    {
        if (isConditionEditorOpen)
        {
            return;
        }
        if (routine == null || index < 0 || index >= routine.steps.size())
        {
            return;
        }
        jumpToStep(index);
        lastBranchDecision = null;
        if (getCurrentStep() != null && getCurrentStep().type == StepType.END_IF)
        {
            while (getCurrentStep() != null && getCurrentStep().type == StepType.END_IF)
            {
                next();
            }
            return;
        }
        holdNavigatedControlStep();
    }

    private void holdNavigatedControlStep()
    {
        RoutineStep step = getCurrentStep();
        isHoldingNavigatedControlStep = step != null && (step.condition != null
            || step.type == StepType.IF_CONDITION
            || step.type == StepType.BRANCH_CONDITION || step.type == StepType.WAIT_CONDITION
            || step.type == StepType.WAIT_SECONDS || step.type == StepType.TIMER_ACTION || step.type == StepType.LOOP);
    }

    public void jumpToStep(int index)
    {
        if (routine == null || index < 0 || index >= routine.steps.size())
        {
            return;
        }
        completedLoopPasses.clear();
        clearConfirmation();
        if (stepIndex != index)
        {
            isHoldingNavigatedControlStep = false;
        }
        stepIndex = index;
        lastLocation = null;
        shouldCheckNearbyRoute = false;
    }

    public void onStepRemoved(int removedIndex)
    {
        completedLoopPasses.clear();
        if (routine == null)
        {
            return;
        }
        clearConfirmation();
        if (stepIndex > removedIndex)
        {
            stepIndex--;
        }
        stepIndex = Math.min(stepIndex, routine.steps.size());
        lastLocation = null;
        shouldCheckNearbyRoute = false;
    }

    public void observeClientTeleportMovement()
    {
        if (confirmation.isWaiting() && !isHoldingNavigatedControlStep)
        {
            confirmation.observeClientTeleportMovement();
        }
    }

    public void observeSceneState(net.runelite.api.GameState state)
    {
        if (canObserveCurrentStep() && confirmation.isWaiting())
        {
            confirmation.observeSceneState(state);
        }
    }

    public void onPosition(WorldPoint location)
    {
        if (location == null || routine == null || isHoldingNavigatedControlStep)
        {
            return;
        }
        boolean teleported = lastLocation != null && (lastLocation.getPlane() != location.getPlane()
            || lastLocation.distanceTo(location) > 16);
        lastLocation = location;
        if (isManualStep())
        {
            return;
        }
        boolean confirmsMovement = confirmation.confirmsMovement(location);
        RoutineStep pending = routine != null && pendingStepIndex >= 0 && pendingStepIndex < routine.steps.size()
            ? routine.steps.get(pendingStepIndex) : null;
        if (teleportDiagnostics.getAsBoolean() && SpellWidgets.isTeleportStep(pending)
            && !location.equals(lastLoggedTeleportLocation))
        {
            lastLoggedTeleportLocation = location;
            LOG.info("Routine Autopilot teleport movement: step={}, location={}, recordedLanding={}, confirmed={}",
                pendingStepIndex + 1, location, pending.resultLocation == null ? null : pending.resultLocation.toWorldPoint(),
                confirmsMovement);
        }
        if (confirmsMovement)
        {
            confirmAction();
            shouldCheckNearbyRoute = teleported;
            return;
        }
        RoutineStep current = getCurrentStep();
        boolean canResync = current != null && (current.type == StepType.WALK || SpellWidgets.isSpellStep(current));
        boolean shouldResynchronize = teleported || shouldCheckNearbyRoute;
        shouldCheckNearbyRoute = false;
        if (shouldResynchronize && canResync)
        {
            int nearbyIndex = RouteResynchronizer.findNearbyStep(routine, stepIndex, location);
            if (nearbyIndex != stepIndex)
            {
                clearConfirmation();
                stepIndex = nearbyIndex;
                return;
            }
        }
        RoutineStep step = getCurrentStep();
        if (step == null || step.type != StepType.WALK)
        {
            return;
        }
        if (step.strictWalkClicks)
        {
            if (strictWalkClicked && step.location != null && step.location.matches(location))
            {
                next();
            }
            return;
        }
        // A nearby later click also makes earlier optional clicks unnecessary.
        int nextStepIndex = stepIndex;
        for (int index = stepIndex; index < routine.steps.size(); index++)
        {
            RoutineStep walkingStep = routine.steps.get(index);
            if (walkingStep.type != StepType.WALK || walkingStep.strictWalkClicks || walkingStep.requiresManualResolution
                || (walkingStep.condition != null && (index != stepIndex || preparedStepIndex != stepIndex)))
            {
                break;
            }
            if (isWithinOptionalWalkClickRadius(walkingStep.location, location))
            {
                nextStepIndex = index + 1;
            }
        }
        if (nextStepIndex != stepIndex)
        {
            stepIndex = nextStepIndex;
        }
    }

    private boolean isWithinOptionalWalkClickRadius(RoutePoint point, WorldPoint location)
    {
        return point != null && point.plane == location.getPlane()
            && point.toWorldPoint().distanceTo(location) <= Math.max(0, walkingClickTolerance.getAsInt());
    }

    public void onDialogueKey(Client client, DialogueKeyboard.Selection selection)
    {
        if (!canObserveCurrentStep())
        {
            return;
        }

        RoutineStep step = getCurrentStep();
        if (isManualStep() || confirmation.isWaiting() || !DialogueOutcomes.isDialogueChoice(step))
        {
            return;
        }
        boolean matches = step.dialogueContinue ? selection.isContinue
            : DialogueOutcomes.matchesChoice(step.dialogueChoice, selection.choice);
        if (!matches)
        {
            return;
        }
        pendingStepIndex = stepIndex;
        confirmation.startDialogue(step, client, selection.previousDialogue);
    }

    public void onClick(Client client, MenuOptionClicked event)
    {
        RoutineStep step = getCurrentStep();
        boolean isTeleport = teleportDiagnostics.getAsBoolean() && SpellWidgets.isTeleportStep(step);
        handleClick(client, event);
        if (isTeleport)
        {
            LOG.info("Routine Autopilot teleport click: step={}, expected={} / {}, expectedAction={}, expectedWidget={}, "
                    + "clicked={} / {}, action={}, id={}, widget={}, waiting={}",
                stepIndex + 1, step.option, step.target, step.menuAction, step.spellWidgetId,
                event.getMenuOption(), event.getMenuTarget(), event.getMenuAction(), event.getId(),
                SpellWidgets.getSpellWidgetId(event), confirmation.isWaiting());
        }
    }

    private void handleClick(Client client, MenuOptionClicked event)
    {
        RoutineStep step = getCurrentStep();
        if (isHoldingNavigatedControlStep || step == null || step.requiresManualResolution)
        {
            return;
        }
        if (step.type == StepType.KILL_NPCS || step.type == StepType.WAIT_SLAYER || step.type == StepType.LOAD_SETUP)
        {
            return;
        }
        cancelPendingSceneActionIfTargetChanged(client, event);
        if (event.getMenuAction() == net.runelite.api.MenuAction.WALK)
        {
            handleWalkingClick(client);
            return;
        }
        if (InterfaceClosures.isLegacyCloseStep(step) && InterfaceClosures.isCloseClick(event))
        {
            pendingCloseGroup = InterfaceClosures.findOpenGroup(client, event);
            return;
        }
        if (step.type == StepType.WALK)
        {
            step = getUpcomingRoute().interaction;
            if (step == null || step.requiresManualResolution)
            {
                return;
            }
            for (int index = stepIndex; index < routine.steps.size()
                && routine.steps.get(index).type == StepType.WALK; index++)
            {
                RoutineStep walkingStep = routine.steps.get(index);
                if (walkingStep.strictWalkClicks || walkingStep.requiresManualResolution)
                {
                    return;
                }
            }
        }
        if (confirmation.isWaiting() && pendingStepIndex == routine.steps.indexOf(step) && SpellWidgets.isTeleportStep(step))
        {
            return;
        }
        if (InventoryActions.isDrop(step) && "Drop".equalsIgnoreCase(Text.removeTags(event.getMenuOption())))
        {
            int clickedItem = InventoryActions.getItemId(event);
            int recordedItem = InventoryActions.getItemId(step);
            boolean matchesItem = clickedItem > 0 && recordedItem > 0 && clickedItem == recordedItem;
            boolean matchesName = step.target != null
                && ActionText.matches(step.target, event.getMenuTarget());
            if (matchesItem || matchesName)
            {
                pendingStepIndex = routine.steps.indexOf(step);
                confirmation.start(step, client, null, clickedItem);
            }
            return;
        }
        if (step.spellWidgetId != 0 && step.spellWidgetId != SpellWidgets.getSpellWidgetId(event))
        {
            return;
        }
        if (SpellWidgets.isSpellStep(step)
            && !ActionText.matches(step.target, event.getMenuTarget()))
        {
            return;
        }
        if (DialogueOutcomes.isDialogueChoice(step)
            && (step.dialogueContinue || (step.dialogueChoice != null && !step.dialogueChoice.isEmpty())))
        {
            if (!DialogueOutcomes.isDialogueGroup(event.getParam1() >>> 16))
            {
                return;
            }
            boolean matches = step.dialogueContinue ? DialogueOutcomes.isContinue(event)
                : DialogueOutcomes.matchesChoice(step.dialogueChoice, DialogueOutcomes.clickedChoice(client, event));
            if (matches)
            {
                pendingStepIndex = routine.steps.indexOf(step);
                confirmation.start(step, client, null);
            }
            return;
        }
        int targetId = event.getId();
        NPC npc = null;
        if (step.type == StepType.NPC)
        {
            npc = SceneTargetMatcher.clickedNpc(client, event);
            if (!SceneTargetMatcher.isExpectedNpc(client, step, npc))
            {
                return;
            }
            targetId = npc.getId();
        }
        if (step.type == StepType.OBJECT && !SceneTargetMatcher.matchesObject(
            step, targetId, SceneTargetMatcher.objectClickLocation(client, event)))
        {
            return;
        }
        if (ItemInteractionOutcomes.isGroundPickup(step))
        {
            if (StepClassifier.classify(event.getMenuAction()) != StepType.GROUND_ITEM
                || !ItemInteractionOutcomes.matchesGroundPickup(step, targetId, Text.removeTags(event.getMenuOption())))
            {
                return;
            }
            pendingStepIndex = routine.steps.indexOf(step);
            confirmation.start(step, client, null);
            return;
        }
        if (step.type == StepType.GROUND_ITEM && !SceneTargetMatcher.matchesObject(
            step, targetId, SceneTargetMatcher.objectClickLocation(client, event)))
        {
            return;
        }
        if (step.type == StepClassifier.classify(event.getMenuAction())
            && (step.menuAction == null || step.menuAction.equals(event.getMenuAction().name()))
            && matchesWidgetItem(step, event)
            && step.targetId == targetId
            && step.option.equals(Text.removeTags(event.getMenuOption())))
        {
            pendingStepIndex = routine.steps.indexOf(step);
            int clickedItem = ShopWidgets.isPurchase(step) ? ShopWidgets.getItemId(event) : -1;
            confirmation.start(step, client, npc, clickedItem);
        }
    }

    public int getKillCount()
    {
        return npcKillCounter.getKills();
    }

    public boolean isDynamicSlayerStep()
    {
        RoutineStep step = getCurrentStep();
        return step != null && (step.type == StepType.WAIT_SLAYER
            || (step.type == StepType.KILL_NPCS && step.useSlayerRemaining));
    }

    public int getSlayerRemaining()
    {
        return slayerRemaining;
    }

    private void cancelPendingSceneActionIfTargetChanged(Client client, MenuOptionClicked event)
    {
        if (!confirmation.isWaiting() || pendingStepIndex < 0)
        {
            return;
        }
        RoutineStep pending = routine.steps.get(pendingStepIndex);
        StepType clickedType = StepClassifier.classify(event.getMenuAction());
        if (pending.type == StepType.OBJECT && clickedType == StepType.OBJECT
            && (!ActionText.matches(pending.option, event.getMenuOption())
                || !SceneTargetMatcher.matchesObject(pending, event.getId(),
                    SceneTargetMatcher.objectClickLocation(client, event))))
        {
            clearConfirmation();
        }
        else if (pending.type == StepType.NPC && clickedType == StepType.NPC
            && (!ActionText.matches(pending.option, event.getMenuOption())
                || !SceneTargetMatcher.isExpectedNpc(client, pending, SceneTargetMatcher.clickedNpc(client, event))))
        {
            clearConfirmation();
        }
    }

    private void handleWalkingClick(Client client)
    {
        RoutineStep step = getCurrentStep();
        if (step == null || step.type != StepType.WALK)
        {
            return;
        }
        net.runelite.api.Tile tile = SceneSelection.selectedTile(client);
        net.runelite.api.Point mouse = client.getMouseCanvasPosition();
        boolean isOverScene = mouse != null && mouse.getX() >= client.getViewportXOffset()
            && mouse.getX() < client.getViewportXOffset() + client.getViewportWidth()
            && mouse.getY() >= client.getViewportYOffset()
            && mouse.getY() < client.getViewportYOffset() + client.getViewportHeight();
        if (isOverScene && tile != null && acceptWalkingClick(tile.getWorldLocation()))
        {
            return;
        }
        pendingStrictWalkClick = true;
        previousWalkDestination = client.getLocalDestinationLocation() == null ? null
            : WorldPoint.fromLocal(client, client.getLocalDestinationLocation());
    }

    boolean acceptWalkingClick(WorldPoint clickedTile)
    {
        if (routine == null || clickedTile == null)
        {
            return false;
        }
        RoutineStep current = getCurrentStep();
        if (current == null || (current.condition != null && preparedStepIndex != stepIndex))
        {
            return false;
        }
        for (int index = stepIndex; index < routine.steps.size(); index++)
        {
            RoutineStep step = routine.steps.get(index);
            if (step.type != StepType.WALK || step.requiresManualResolution
                || (index != stepIndex && step.condition != null))
            {
                return false;
            }
            if (!step.strictWalkClicks)
            {
                continue;
            }
            if (step.location != null && step.location.matches(clickedTile))
            {
                clearConfirmation();
                stepIndex = index;
                strictWalkClicked = true;
                return true;
            }
            return false;
        }
        return false;
    }

    public void checkWalkingClick(Client client)
    {
        if (!pendingStrictWalkClick)
        {
            return;
        }
        pendingStrictWalkClick = false;
        if (client.getLocalDestinationLocation() == null)
        {
            return;
        }
        WorldPoint destination = WorldPoint.fromLocal(client, client.getLocalDestinationLocation());
        if (!destination.equals(previousWalkDestination))
        {
            acceptWalkingClick(destination);
        }
        previousWalkDestination = null;
    }

    private boolean matchesWidgetItem(RoutineStep step, MenuOptionClicked event)
    {
        if (ItemInteractionOutcomes.isBankTransfer(step) || ItemInteractionOutcomes.isUnequip(step)
            || ItemInteractionOutcomes.isEquip(step))
        {
            return ItemInteractionOutcomes.itemId(step) > 0
                && ItemInteractionOutcomes.itemId(step) == InventoryActions.getItemId(event);
        }
        if (InventoryActions.isDrop(step))
        {
            int recordedItem = InventoryActions.getItemId(step);
            int clickedItem = InventoryActions.getItemId(event);
            if (recordedItem > 0 && clickedItem > 0)
            {
                return recordedItem == clickedItem;
            }
            return step.target != null && ActionText.matches(step.target, event.getMenuTarget());
        }
        if (!ShopWidgets.isPurchase(step))
        {
            return true;
        }
        if (step.widgetId == 0)
        {
            return step.target != null && ActionText.matches(step.target, event.getMenuTarget());
        }
        return step.widgetItemId == ShopWidgets.getItemId(event);
    }
}
