package com.routineautopilot.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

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
        // Snapshot of the top-level InterfaceID names in RuneLite 1.13.10.
        try (InputStream stream = InterfaceChoices.class.getResourceAsStream("interfaces.txt"))
        {
            if (stream == null)
            {
                throw new IllegalStateException("Interface choices resource is missing");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)))
            {
                String line;
                while ((line = reader.readLine()) != null)
                {
                    int separator = line.indexOf(' ');
                    int id = Integer.parseInt(line.substring(0, separator));
                    String name = line.substring(separator + 1);
                    choices.add(new Choice(id, readableName(name)));
                }
            }
        }
        catch (IOException exception)
        {
            throw new IllegalStateException("Cannot read interface choices", exception);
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
