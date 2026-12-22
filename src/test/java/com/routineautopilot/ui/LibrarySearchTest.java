package com.routineautopilot.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public class LibrarySearchTest
{
    @Test
    public void matchesWordsWithoutCaseSensitivityOrOrdering()
    {
        assertTrue(LibrarySearch.matches("Herb routes Savix", "  SAVIX   herb "));
        assertFalse(LibrarySearch.matches("Herb routes Savix", "herb fishing"));
    }

    @Test
    public void emptySearchMatchesEveryEntry()
    {
        assertTrue(LibrarySearch.matches(null, ""));
        assertTrue(LibrarySearch.matches("Banking", "   "));
    }
}
