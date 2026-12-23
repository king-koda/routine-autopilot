package com.routineautopilot.model;

import java.util.ArrayList;
import java.util.List;

public class RoutineCondition
{
    public enum Kind
    {
        ALL, ANY, NOT, INVENTORY_ITEM, EQUIPMENT_ITEM, BANK_ITEM, LOCATION,
        NPC_NEAR, OBJECT_NEAR, INTERFACE_OPEN, SLAYER_REMAINING, SKILL_LEVEL, VARBIT, VARP,
        INVENTORY_CLUE_SCROLL, INVENTORY_HERB_SEED, GAME_MESSAGE, SOUND_PLAYED, WORLD, TIMER_FINISHED;

        @Override
        public String toString()
        {
            switch (this)
            {
                case ALL: return "All conditions";
                case ANY: return "Any condition";
                case NOT: return "Not";
                case INVENTORY_ITEM: return "Inventory item";
                case INVENTORY_CLUE_SCROLL: return "Clue scroll in inventory";
                case INVENTORY_HERB_SEED: return "Herb seeds in inventory";
                case EQUIPMENT_ITEM: return "Equipped item";
                case BANK_ITEM: return "Bank item";
                case LOCATION: return "Player location";
                case NPC_NEAR: return "Nearby NPC";
                case OBJECT_NEAR: return "Nearby object";
                case INTERFACE_OPEN: return "Interface open";
                case SLAYER_REMAINING: return "Slayer kills remaining";
                case SKILL_LEVEL: return "Skill level";
                case VARBIT: return "Game varbit";
                case VARP: return "Game varp";
                case GAME_MESSAGE: return "Game message";
                case SOUND_PLAYED: return "Sound played";
                case WORLD: return "Current world";
                case TIMER_FINISHED: return "Timer finished";
                default: return name();
            }
        }
    }

    public enum Comparison
    {
        AT_LEAST, AT_MOST, EQUAL, NOT_EQUAL;

        @Override
        public String toString()
        {
            switch (this)
            {
                case AT_LEAST: return "At least";
                case AT_MOST: return "At most";
                case EQUAL: return "Equals";
                case NOT_EQUAL: return "Does not equal";
                default: return name();
            }
        }

        public boolean matches(int actual, int expected)
        {
            switch (this)
            {
                case AT_LEAST: return actual >= expected;
                case AT_MOST: return actual <= expected;
                case EQUAL: return actual == expected;
                case NOT_EQUAL: return actual != expected;
                default: return false;
            }
        }
    }

    public Kind kind = Kind.ALL;
    public Comparison comparison = Comparison.AT_LEAST;
    public int id = -1;
    public int value = 1;
    public int x;
    public int y;
    public int plane;
    public int radius = 5;
    public String skill = "ATTACK";
    public boolean useBoostedLevel;
    public String message = "";
    public int withinSeconds = 10;
    public String timerId;
    public String timerName;
    public List<RoutineCondition> children = new ArrayList<>();

    @Override
    public String toString()
    {
        if (isGroup())
        {
            return kind.toString();
        }
        if (kind == Kind.GAME_MESSAGE)
        {
            return "Game message contains " + message + " within " + withinSeconds + "s";
        }
        if (kind == Kind.SOUND_PLAYED)
        {
            return "Sound " + id + " within " + withinSeconds + "s";
        }
        if (kind == Kind.WORLD)
        {
            return "World " + value;
        }
        if (kind == Kind.TIMER_FINISHED)
        {
            return "Timer " + (timerName == null ? "(not selected)" : timerName) + " has finished";
        }
        if (kind == Kind.LOCATION && comparison != null)
        {
            boolean matchesInside = comparison.matches(1, value);
            boolean matchesOutside = comparison.matches(0, value);
            String location = "within " + radius + " tiles of (" + x + ", " + y + ", plane " + plane + ")";
            if (matchesInside && !matchesOutside)
            {
                return "Player " + location;
            }
            if (!matchesInside && matchesOutside)
            {
                return "Player not " + location;
            }
        }
        return kind + " " + (kind == Kind.LOCATION ? x + ", " + y + ", " + plane : kind == Kind.SKILL_LEVEL ? skill : id)
            + " " + comparison + " " + value;
    }

    public boolean isValid(int depth)
    {
        if (kind == null || comparison == null || depth > 5)
        {
            return false;
        }
        if (isGroup())
        {
            return children != null && !children.isEmpty() && children.size() <= 30
                && (kind != Kind.NOT || children.size() == 1)
                && children.stream().allMatch(child -> child != null && child.isValid(depth + 1));
        }
        if (kind == Kind.LOCATION)
        {
            return x >= 0 && y >= 0 && plane >= 0 && plane <= 3 && radius >= 0 && radius <= 32;
        }
        if (kind == Kind.GAME_MESSAGE)
        {
            return message != null && !message.trim().isEmpty() && message.length() <= 200
                && withinSeconds >= 1 && withinSeconds <= 300;
        }
        if (kind == Kind.SOUND_PLAYED)
        {
            return id >= 0 && withinSeconds >= 1 && withinSeconds <= 300;
        }
        if (kind == Kind.WORLD)
        {
            return comparison == Comparison.EQUAL && value > 0 && value <= 9999;
        }
        if (kind == Kind.TIMER_FINISHED)
        {
            return timerId != null && !timerId.isBlank();
        }
        if (kind == Kind.SKILL_LEVEL)
        {
            try
            {
                net.runelite.api.Skill.valueOf(skill);
                return true;
            }
            catch (IllegalArgumentException | NullPointerException exception)
            {
                return false;
            }
        }
        if (kind == Kind.SLAYER_REMAINING || kind == Kind.INVENTORY_CLUE_SCROLL || kind == Kind.INVENTORY_HERB_SEED)
        {
            return true;
        }
        return id >= 0 && radius >= 0 && radius <= 32;
    }

    public RoutineCondition copy()
    {
        RoutineCondition copy = new RoutineCondition();
        copy.kind = kind;
        copy.comparison = comparison;
        copy.id = id;
        copy.value = value;
        copy.x = x;
        copy.y = y;
        copy.plane = plane;
        copy.radius = radius;
        copy.skill = skill;
        copy.useBoostedLevel = useBoostedLevel;
        copy.message = message;
        copy.withinSeconds = withinSeconds;
        copy.timerId = timerId;
        copy.timerName = timerName;
        if (children != null)
        {
            for (RoutineCondition child : children)
            {
                copy.children.add(child.copy());
            }
        }
        return copy;
    }

    public boolean isGroup()
    {
        return kind == Kind.ALL || kind == Kind.ANY || kind == Kind.NOT;
    }
}
