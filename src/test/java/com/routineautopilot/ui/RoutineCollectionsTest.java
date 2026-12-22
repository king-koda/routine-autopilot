package com.routineautopilot.ui;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCategory;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.*;

public class RoutineCollectionsTest
{
    @Test
    public void favouritesOnlyIncludesStarredRoutines()
    {
        Routine farming = routine("Farming", 0, 0);
        Routine banking = routine("Banking", 0, 0);
        farming.isFavourite = true;

        assertEquals(Arrays.asList(farming), RoutineCollections.favourites(Arrays.asList(banking, farming)));
    }

    @Test
    public void recentAndMostUsedUseTheirRespectiveUsageFields()
    {
        Routine farming = routine("Farming", 8, 100);
        Routine banking = routine("Banking", 2, 200);
        Routine unused = routine("Unused", 0, 0);
        List<Routine> routines = Arrays.asList(unused, banking, farming);

        assertEquals(Arrays.asList(banking, farming), RoutineCollections.recent(routines));
        assertEquals(Arrays.asList(farming, banking), RoutineCollections.mostUsed(routines));
    }

    @Test
    public void newlyCreatedRoutinesAppearInRecentWithoutCountingAsUsed()
    {
        Routine created = routine("Created", 0, 0);
        created.createdAt = 300;
        Routine played = routine("Played", 2, 200);
        List<Routine> routines = Arrays.asList(played, created);

        assertEquals(Arrays.asList(created, played), RoutineCollections.recent(routines));
        assertEquals(Arrays.asList(played), RoutineCollections.mostUsed(routines));
    }

    @Test
    public void movesARoutineBetweenCategoriesAndReordersTheDestination()
    {
        Routine farming = routine("Farming", 0, 0);
        Routine banking = routine("Banking", 0, 0);
        Routine travel = routine("Travel", 0, 0);
        farming.id = "farming";
        banking.id = "banking";
        travel.id = "travel";
        banking.categoryId = "daily";
        travel.categoryId = "daily";
        List<Routine> routines = Arrays.asList(farming, banking, travel);

        RoutineCollections.move(routines, farming, "daily", "travel", false);

        assertEquals(Arrays.asList(banking, farming, travel), RoutineCollections.inCategory(routines, "daily"));
        assertTrue(RoutineCollections.inCategory(routines, null).isEmpty());
    }

    @Test
    public void reordersWithinTheUncategorisedList()
    {
        Routine first = routine("First", 0, 0);
        Routine second = routine("Second", 0, 0);
        first.id = "first";
        second.id = "second";
        List<Routine> routines = Arrays.asList(first, second);

        RoutineCollections.move(routines, second, null, "first", false);

        assertEquals(Arrays.asList(second, first), RoutineCollections.inCategory(routines, null));
    }

    @Test
    public void preventsMovingSubroutinesIntoRoutineFoldersAndCards()
    {
        Routine routine = routine("Routine", 0, 0);
        routine.id = "routine";
        Routine subroutine = routine("Subroutine", 0, 0);
        subroutine.id = "subroutine";
        subroutine.isSubroutine = true;
        List<Routine> routines = Arrays.asList(routine, subroutine);

        assertFalse(RoutineCollections.canMove(routines, java.util.Collections.emptyList(),
            subroutine, null, null, false));
        assertFalse(RoutineCollections.canMove(routines, java.util.Collections.emptyList(),
            subroutine, null, routine.id, true));
        assertFalse(RoutineCollections.canMove(routines, java.util.Collections.emptyList(),
            routine, null, null, true));
    }

    @Test
    public void allowsMovingWithinTheSameSectionToAnAvailableCategory()
    {
        Routine subroutine = routine("Subroutine", 0, 0);
        subroutine.id = "subroutine";
        subroutine.isSubroutine = true;
        RoutineCategory category = new RoutineCategory();
        category.id = "subroutine-category";
        category.isSubroutineCategory = true;

        assertTrue(RoutineCollections.canMove(Arrays.asList(subroutine), Arrays.asList(category),
            subroutine, category.id, null, true));
        assertFalse(RoutineCollections.canMove(Arrays.asList(subroutine), Arrays.asList(category),
            subroutine, "missing", null, true));
    }

    private Routine routine(String name, int usageCount, long lastUsedAt)
    {
        Routine routine = new Routine();
        routine.name = name;
        routine.usageCount = usageCount;
        routine.lastUsedAt = lastUsedAt;
        return routine;
    }
}
