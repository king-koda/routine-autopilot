package com.routineautopilot.ui;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ItemSearchRankingTest
{
    @Test
    public void exactAndPrefixMatchesAppearBeforeOtherMatches()
    {
        List<String> names = new ArrayList<>(List.of("Super dragon bones", "Redragon token", "Dragon bones", "Dragon"));
        names.sort(ItemSearchRanking.forQuery(" dragon "));

        assertEquals(List.of("Dragon", "Dragon bones", "Super dragon bones", "Redragon token"), names);
    }

    @Test
    public void emptySearchSortsAlphabeticallyIgnoringCase()
    {
        List<String> names = new ArrayList<>(List.of("Zamorak", "apple", "Banana"));
        names.sort(ItemSearchRanking.forQuery(""));

        assertEquals(List.of("apple", "Banana", "Zamorak"), names);
    }
}
