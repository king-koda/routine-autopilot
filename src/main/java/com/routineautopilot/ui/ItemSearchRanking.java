package com.routineautopilot.ui;

import java.util.Comparator;
import java.util.Locale;

class ItemSearchRanking
{
    static Comparator<String> forQuery(String query)
    {
        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        return Comparator.comparingInt((String name) -> matchRank(name, normalizedQuery))
            .thenComparing(String.CASE_INSENSITIVE_ORDER);
    }

    private static int matchRank(String name, String query)
    {
        String normalizedName = name.toLowerCase(Locale.ROOT);
        if (normalizedName.equals(query))
        {
            return 0;
        }
        if (normalizedName.startsWith(query))
        {
            return 1;
        }
        if (normalizedName.contains(" " + query))
        {
            return 2;
        }
        return 3;
    }
}
