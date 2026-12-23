package com.routineautopilot.model;

import com.routineautopilot.interaction.KillTargetMatcher;

import java.util.ArrayList;
import java.util.List;

public class RoutineStep
{
    public StepType type;
    public String customName;
    public RoutineCondition condition;
    public int waitSeconds = 1;
    public String timerId;
    public String timerName;
    public RoutineTimer.Action timerAction;
    public int targetWorld;
    public int skipWhenFalse = 1;
    public int loopBackSteps = 1;
    public int loopIterations;
    public boolean requiresManualResolution;
    public String option;
    public String target;
    public String menuAction;
    public String dialogueChoice;
    public boolean dialogueContinue;
    public int targetId;
    public int spellWidgetId;
    public int interfaceGroupId;
    public int resultWidgetGroup = -1;
    public int actionItemId = -1;
    public int widgetId;
    public int widgetIndex = -1;
    public int widgetItemId = -1;
    public List<RecordedItem> inventoryAfter;
    public RoutePoint location;
    public RoutePoint resultLocation;
    public boolean strictWalkClicks;
    public boolean waitForNpcDeath;
    public int requiredKills = 1;
    public boolean useSlayerRemaining;
    public String inventorySetupName;
    public String linkedSubroutineId;
    public String linkedSubroutineName;
    public List<RoutePoint> route = new ArrayList<>();
    public List<RecordedItem> inventory = new ArrayList<>();

    public String describe()
    {
        if (customName != null && !customName.trim().isEmpty())
        {
            return customName.trim();
        }
        if (type == StepType.SUBROUTINE_LINK)
        {
            return "Subroutine: " + (linkedSubroutineName == null ? "Missing subroutine" : linkedSubroutineName);
        }
        if (dialogueChoice != null && !dialogueChoice.isEmpty())
        {
            return "Choose: " + dialogueChoice;
        }
        if (dialogueContinue)
        {
            return "Continue dialogue";
        }
        if (type == StepType.WAIT_SECONDS)
        {
            return "Wait for " + waitSeconds + " seconds";
        }
        if (type == StepType.TIMER_ACTION)
        {
            return (timerAction == null ? "Timer" : timerAction.toString()) + " timer: "
                + (timerName == null ? "Missing timer" : timerName);
        }
        if (type == StepType.WORLD_HOP)
        {
            return targetWorld > 0 ? "Hop to world " + targetWorld : "Hop to another world";
        }
        if (type == StepType.IF_CONDITION)
        {
            return "IF condition";
        }
        if (type == StepType.END_IF)
        {
            return "End IF";
        }
        if (type == StepType.LOOP)
        {
            return "Loop previous " + loopBackSteps + " steps"
                + (loopIterations == 0 ? " indefinitely" : " · " + loopIterations + " passes");
        }
        if (type == StepType.BRANCH_CONDITION)
        {
            return "Check condition (skip " + skipWhenFalse + " if false)";
        }
        if (type == StepType.WAIT_CONDITION)
        {
            return "Wait for condition";
        }
        if (type == StepType.LOAD_SETUP)
        {
            return "Load setup: " + inventorySetupName;
        }
        if (type == StepType.KILL_NPCS)
        {
            return useSlayerRemaining ? "Complete Slayer task: " + KillTargetMatcher.displayName(target)
                : KillTargetMatcher.countLabel(target, requiredKills);
        }
        if (type == StepType.WAIT_SLAYER)
        {
            return "Wait for Slayer task completion";
        }
        if (type == StepType.NPC && waitForNpcDeath && "Attack".equalsIgnoreCase(option))
        {
            return "Kill " + KillTargetMatcher.displayName(target);
        }
        if (type == StepType.NPC)
        {
            return (option + " " + KillTargetMatcher.displayName(target)).trim();
        }
        if (type == StepType.CLOSE_INTERFACE)
        {
            return "Close " + target;
        }
        if (type == StepType.WALK)
        {
            return "Follow the route";
        }
        return (option + " " + target).trim();
    }
}
