package com.routineautopilot.interaction;

import net.runelite.client.util.Text;

public class ActionText
{
    public static boolean matches(String first, String second)
    {
        return first != null && second != null && normalize(first).equalsIgnoreCase(normalize(second));
    }

    private static String normalize(String text)
    {
        return Text.removeTags(text).replace('\u00a0', ' ').trim().replaceAll("\\s+", " ");
    }
}
