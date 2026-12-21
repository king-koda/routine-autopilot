package com.routineautopilot.interaction;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.Locale;
import net.runelite.client.util.Text;

public class KillTargetMatcher
{
    public static boolean isAttackStep(RoutineStep step)
    {
        return step != null && step.type == StepType.NPC && "Attack".equalsIgnoreCase(step.option);
    }

    public static boolean matches(RoutineStep step, int npcId, String npcName)
    {
        if (step == null || step.type != StepType.KILL_NPCS)
        {
            return false;
        }
        if (step.targetId > 0 && step.targetId == npcId)
        {
            return true;
        }
        String expectedName = normalizeName(step.target);
        return !expectedName.isEmpty() && expectedName.equals(normalizeName(npcName));
    }

    static String normalizeName(String name)
    {
        if (name == null)
        {
            return "";
        }
        return cleanDisplayName(name)
            .trim().toLowerCase(Locale.ROOT);
    }

    public static String displayName(String name)
    {
        if (name == null || name.trim().isEmpty())
        {
            return "NPC";
        }
        return cleanDisplayName(name);
    }

    private static String cleanDisplayName(String name)
    {
        return Text.removeTags(name)
            .replaceAll("(?i)\\s*\\(level[ -]\\d+\\)", "")
            .replaceAll("(?i)\\s*\\(max hit:\\s*\\d+\\)", "").trim();
    }

    public static String countLabel(String name, int count)
    {
        String singular = displayName(name);
        if (count == 1)
        {
            return "Kill 1 " + singular;
        }
        String lower = singular.toLowerCase(Locale.ROOT);
        String plural = singular;
        if (lower.endsWith("y") && lower.length() > 1
            && "aeiou".indexOf(lower.charAt(lower.length() - 2)) < 0)
        {
            plural = singular.substring(0, singular.length() - 1) + "ies";
        }
        else if (lower.endsWith("ch") || lower.endsWith("sh") || lower.endsWith("x") || lower.endsWith("z"))
        {
            plural = singular + "es";
        }
        else if (!lower.endsWith("s"))
        {
            plural = singular + "s";
        }
        return count > 0 ? "Kill " + count + " " + plural : "Kill " + plural;
    }
}
