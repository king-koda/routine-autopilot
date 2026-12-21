package com.routineautopilot.overlay;

import com.routineautopilot.model.RoutineCondition;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

class ConditionInstructions
{
    static List<String> lines(RoutineCondition condition,
        BiFunction<RoutineCondition.Kind, Integer, String> resolveName)
    {
        List<String> lines = new ArrayList<>();
        lines.add("If");
        appendCondition(lines, condition, resolveName, "", "");
        return lines;
    }

    private static void appendCondition(List<String> lines, RoutineCondition condition,
        BiFunction<RoutineCondition.Kind, Integer, String> resolveName, String indent, String prefix)
    {
        if (condition == null || condition.kind == null)
        {
            lines.add(indent + prefix + "Condition unavailable");
            return;
        }
        if (condition.isGroup())
        {
            lines.add(indent + prefix + (condition.kind == RoutineCondition.Kind.ALL ? "All of:"
                : condition.kind == RoutineCondition.Kind.ANY ? "Any of:" : "Not:"));
            if (condition.children == null || condition.children.isEmpty())
            {
                lines.add(indent + "  No conditions");
                return;
            }
            for (int index = 0; index < condition.children.size(); index++)
            {
                String join = index == 0 ? "" : condition.kind == RoutineCondition.Kind.ALL ? "AND " : "OR ";
                appendCondition(lines, condition.children.get(index), resolveName, indent + "  ", join);
            }
            return;
        }
        lines.add(indent + prefix + describeLeaf(condition, resolveName));
    }

    private static String describeLeaf(RoutineCondition condition,
        BiFunction<RoutineCondition.Kind, Integer, String> resolveName)
    {
        if (condition.kind == RoutineCondition.Kind.LOCATION)
        {
            String location = "Within " + condition.radius + " tiles of (" + condition.x + ", " + condition.y
                + ", plane " + condition.plane + ")";
            return describeBoolean(condition, location);
        }
        if (condition.kind == RoutineCondition.Kind.GAME_MESSAGE)
        {
            return "Game message contains \"" + condition.message + "\" within " + condition.withinSeconds + "s";
        }
        if (condition.kind == RoutineCondition.Kind.SOUND_PLAYED)
        {
            return "Sound " + condition.id + " played within " + condition.withinSeconds + "s";
        }
        if (condition.kind == RoutineCondition.Kind.SKILL_LEVEL)
        {
            return condition.skill + " level " + comparisonText(condition);
        }
        String name = resolveName.apply(condition.kind, condition.id);
        if (name == null || name.isEmpty())
        {
            name = "ID " + condition.id;
        }
        switch (condition.kind)
        {
            case INVENTORY_ITEM: return "Inventory: " + name + " " + comparisonText(condition);
            case EQUIPMENT_ITEM: return "Equipment: " + name + " " + comparisonText(condition);
            case BANK_ITEM: return "Bank: " + name + " " + comparisonText(condition);
            case NPC_NEAR: return "Nearby " + name + " within " + condition.radius + " tiles " + comparisonText(condition);
            case OBJECT_NEAR: return "Nearby " + name + " within " + condition.radius + " tiles " + comparisonText(condition);
            case INTERFACE_OPEN: return describeBoolean(condition, name + " open");
            default: return condition.kind + " " + comparisonText(condition);
        }
    }

    private static String describeBoolean(RoutineCondition condition, String description)
    {
        if (condition.comparison == null)
        {
            return description;
        }
        boolean matchesFalse = condition.comparison.matches(0, condition.value);
        boolean matchesTrue = condition.comparison.matches(1, condition.value);
        if (matchesTrue && !matchesFalse)
        {
            return description;
        }
        if (matchesFalse && !matchesTrue)
        {
            return "Not: " + description;
        }
        return description + (matchesTrue ? " (either state)" : " (no state matches)");
    }

    private static String comparisonText(RoutineCondition condition)
    {
        if (condition.comparison == null)
        {
            return "(comparison unavailable)";
        }
        switch (condition.comparison)
        {
            case AT_LEAST: return "at least " + condition.value;
            case AT_MOST: return "at most " + condition.value;
            case EQUAL: return "equals " + condition.value;
            case NOT_EQUAL: return "does not equal " + condition.value;
            default: return "(comparison unavailable)";
        }
    }
}
