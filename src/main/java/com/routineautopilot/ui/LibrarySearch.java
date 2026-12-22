package com.routineautopilot.ui;

import java.util.Locale;

class LibrarySearch
{
    static String normalize(String text)
    {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    static boolean matches(String searchableText, String query)
    {
        String normalizedQuery = normalize(query);
        if (normalizedQuery.isEmpty())
        {
            return true;
        }
        String normalizedText = normalize(searchableText);
        for (String word : normalizedQuery.split("\\s+"))
        {
            if (!normalizedText.contains(word))
            {
                return false;
            }
        }
        return true;
    }
}
