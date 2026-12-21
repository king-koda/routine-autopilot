package com.routineautopilot.activities;

import com.routineautopilot.model.Routine;
import com.routineautopilot.sharing.RoutineTags;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.runelite.client.util.Text;

public class ActivityAssignments
{
    private static final String[] HUNTER_TARGETS = {
        "Tropical Wagtail", "Wild Kebbit", "Sapphire Glacialis", "Swamp Lizard", "Spined Larupia",
        "Barb-tailed Kebbit", "Snowy Knight", "Prickly Kebbit", "Embertailed Jerboa", "Horned Graahk",
        "Spotted Kebbit", "Black Warlock", "Orange Salamander", "Razor-backed Kebbit", "Sabre-toothed Kebbit",
        "Grey Chinchompa", "Sabre-toothed Kyatt", "Dark Kebbit", "Pyre Fox", "Red Salamander",
        "Wyrmscraig Goat", "Carnivorous Chinchompa", "Red Chinchompa", "Sunlight Moth", "Dashing Kebbit",
        "Sunlight Antelope", "Moonlight Moth", "Tecu Salamander", "Herbiboar", "Moonlight Antelope"
    };
    public static String readHunterMessage(String message)
    {
        if (message == null)
        {
            return null;
        }
        String text = Text.standardize(message).toLowerCase(Locale.ROOT);
        String marker = "your current rumour target is";
        int start = text.indexOf(marker);
        if (start < 0)
        {
            return null;
        }
        String target = text.substring(start + marker.length());
        for (String name : HUNTER_TARGETS)
        {
            if (target.matches(".*\\b" + java.util.regex.Pattern.quote(name.toLowerCase(Locale.ROOT)) + "s?\\b.*"))
            {
                return name;
            }
        }
        return null;
    }

    public static List<String> targets(Routine routine, ActivityType type)
    {
        List<String> targets = type == ActivityType.HUNTER_RUMOUR ? routine.hunterRumours : routine.bountyTasks;
        return targets == null ? new ArrayList<>() : new ArrayList<>(targets);
    }

    public static void setTargets(Routine routine, ActivityType type, List<String> targets)
    {
        List<String> cleaned = RoutineTags.parse(String.join(",", targets));
        if (type == ActivityType.HUNTER_RUMOUR)
        {
            routine.hunterRumours = cleaned;
        }
        else
        {
            routine.bountyTasks = cleaned;
        }
        if (!cleaned.isEmpty())
        {
            String tag = type == ActivityType.HUNTER_RUMOUR ? "hunter" : "sailing";
            routine.tags = RoutineTags.parse(String.join(",", routine.tags == null ? new ArrayList<>() : routine.tags) + "," + tag);
        }
    }

    public static boolean matches(Routine routine, ActivityType type, String target)
    {
        return target != null && targets(routine, type).stream().anyMatch(name -> name.equalsIgnoreCase(target));
    }

    public static void suggestFromSteps(Routine routine, ActivityType type, Set<String> activeTargets,
        List<com.routineautopilot.model.RoutineStep> steps)
    {
        List<String> targets = targets(routine, type);
        for (String target : activeTargets)
        {
            boolean isMatching = steps.stream().anyMatch(step -> step != null && step.target != null
                && Text.standardize(step.target).equalsIgnoreCase(target));
            if (isMatching && targets.stream().noneMatch(target::equalsIgnoreCase))
            {
                targets.add(target);
            }
        }
        setTargets(routine, type, targets);
    }
}
