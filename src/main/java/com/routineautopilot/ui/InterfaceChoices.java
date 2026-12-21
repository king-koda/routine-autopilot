package com.routineautopilot.ui;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.runelite.api.gameval.InterfaceID;

final class InterfaceChoices
{
    static final class Choice
    {
        final int id;
        final String name;

        Choice(int id, String name)
        {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString()
        {
            return name + " (" + id + ")";
        }
    }

    private static final List<Choice> INTERFACES = loadInterfaces();

    private static List<Choice> loadInterfaces()
    {
        List<Choice> choices = new ArrayList<>();
        Set<Integer> interfaceIds = new HashSet<>();
        for (Field field : InterfaceID.class.getFields())
        {
            if (field.getType() != int.class || !Modifier.isStatic(field.getModifiers()))
            {
                continue;
            }
            try
            {
                int id = field.getInt(null);
                if (interfaceIds.add(id))
                {
                    choices.add(new Choice(id, readableName(field.getName())));
                }
            }
            catch (IllegalAccessException exception)
            {
                throw new IllegalStateException("Cannot read RuneLite interface names", exception);
            }
        }
        choices.sort(Comparator.comparing(choice -> choice.name));
        return List.copyOf(choices);
    }

    static List<Choice> search(String query)
    {
        String search = query.trim().toLowerCase(Locale.ROOT);
        List<Choice> matches = new ArrayList<>();
        for (Choice choice : INTERFACES)
        {
            if (choice.name.toLowerCase(Locale.ROOT).contains(search) || String.valueOf(choice.id).equals(search))
            {
                matches.add(choice);
            }
        }
        return matches;
    }

    private static String readableName(String name)
    {
        if (name.equals("BANKMAIN")) return "Bank";
        if (name.equals("SHOPMAIN")) return "Shop";
        if (name.equals("BANKSIDE")) return "Bank inventory";
        String words = name.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private InterfaceChoices() {}
}
