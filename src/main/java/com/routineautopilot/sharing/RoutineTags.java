package com.routineautopilot.sharing;

import com.routineautopilot.interaction.KillTargetMatcher;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class RoutineTags
{
    public static void initialise(Routine routine)
    {
        if (routine.tags != null)
        {
            routine.tags = normalise(routine.tags);
            routine.slayerTasks = normalise(routine.slayerTasks);
            return;
        }
        routine.tags = new ArrayList<>();
        routine.slayerTasks = new ArrayList<>();
        suggestFromSteps(routine);
    }

    public static void suggestFromSteps(Routine routine)
    {
        suggestFromSteps(routine, routine.steps);
    }

    public static void suggestFromSteps(Routine routine, List<RoutineStep> steps)
    {
        Set<String> tags = new LinkedHashSet<>(normalise(routine.tags));
        Set<String> tasks = new LinkedHashSet<>(normalise(routine.slayerTasks));
        for (RoutineStep step : steps)
        {
            if (step == null)
            {
                continue;
            }
            if (step.type == StepType.WAIT_SLAYER || (step.type == StepType.KILL_NPCS && step.useSlayerRemaining))
            {
                tags.add("slayer");
                if (step.type == StepType.KILL_NPCS && step.target != null && !step.target.trim().isEmpty())
                {
                    String task = KillTargetMatcher.displayName(step.target).toLowerCase(Locale.ROOT);
                    if (tasks.stream().noneMatch(existing -> taskKey(existing).equals(taskKey(task))))
                    {
                        tasks.add(task);
                    }
                }
            }
        }
        routine.tags = new ArrayList<>(tags);
        routine.slayerTasks = new ArrayList<>(tasks);
    }

    static List<String> normalise(List<String> values)
    {
        Set<String> result = new LinkedHashSet<>();
        if (values == null)
        {
            return new ArrayList<>();
        }
        for (String value : values)
        {
            if (value == null)
            {
                continue;
            }
            String cleaned = value.trim().toLowerCase(Locale.ROOT);
            if (!cleaned.isEmpty() && cleaned.length() <= 80)
            {
                result.add(cleaned);
            }
            if (result.size() == 20)
            {
                break;
            }
        }
        return new ArrayList<>(result);
    }

    public static List<String> parse(String text)
    {
        return normalise(text == null ? null : java.util.Arrays.asList(text.split(",")));
    }

    public static void suggestCurrentSlayerTask(Routine routine, List<RoutineStep> steps, String taskName)
    {
        if (taskName == null || taskName.trim().isEmpty())
        {
            return;
        }
        String expected = taskKey(taskName);
        boolean hasMatchingTarget = steps.stream().anyMatch(step -> step != null && step.target != null
            && (step.type == StepType.KILL_NPCS
                || (step.type == StepType.NPC && "Attack".equalsIgnoreCase(step.option)))
            && expected.equals(taskKey(step.target)));
        if (!hasMatchingTarget)
        {
            return;
        }
        Set<String> tags = new LinkedHashSet<>(normalise(routine.tags));
        Set<String> tasks = new LinkedHashSet<>(normalise(routine.slayerTasks));
        tags.add("slayer");
        tasks.removeIf(existing -> taskKey(existing).equals(expected));
        tasks.add(taskName.trim().toLowerCase(Locale.ROOT));
        routine.tags = new ArrayList<>(tags);
        routine.slayerTasks = new ArrayList<>(tasks);
    }

    public static boolean matchesSlayerTask(Routine routine, String taskName)
    {
        if (routine == null || !normalise(routine.tags).contains("slayer") || taskName == null)
        {
            return false;
        }
        String expected = taskKey(taskName);
        if (expected.isEmpty())
        {
            return false;
        }
        return normalise(routine.slayerTasks).stream().anyMatch(task -> taskKey(task).equals(expected));
    }

    private static String taskKey(String name)
    {
        String cleaned = KillTargetMatcher.displayName(name).toLowerCase(Locale.ROOT).trim();
        if (cleaned.endsWith("ies"))
        {
            return cleaned.substring(0, cleaned.length() - 3) + "y";
        }
        if (cleaned.endsWith("s") && !cleaned.endsWith("ss"))
        {
            return cleaned.substring(0, cleaned.length() - 1);
        }
        return cleaned;
    }
}
