package com.routineautopilot.ui;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCategory;
import java.util.Objects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class RoutineCollections
{
    private static final int QUICK_ACCESS_LIMIT = 5;

    static List<Routine> favourites(List<Routine> routines)
    {
        return routines.stream().filter(routine -> routine.isFavourite)
            .sorted(Comparator.comparing(routine -> routine.name, String.CASE_INSENSITIVE_ORDER))
            .collect(Collectors.toList());
    }

    static List<Routine> mostUsed(List<Routine> routines)
    {
        return routines.stream().filter(routine -> routine.usageCount > 0)
            .sorted(Comparator.comparingInt((Routine routine) -> routine.usageCount).reversed()
                .thenComparing(Comparator.comparingLong((Routine routine) -> routine.lastUsedAt).reversed()))
            .limit(QUICK_ACCESS_LIMIT).collect(Collectors.toList());
    }

    static List<Routine> recent(List<Routine> routines)
    {
        return routines.stream().filter(routine -> recentActivityAt(routine) > 0)
            .sorted(Comparator.comparingLong(RoutineCollections::recentActivityAt).reversed())
            .limit(QUICK_ACCESS_LIMIT).collect(Collectors.toList());
    }

    private static long recentActivityAt(Routine routine)
    {
        return Math.max(routine.createdAt, routine.lastUsedAt);
    }

    static List<Routine> recorded(List<Routine> routines)
    {
        List<Routine> sorted = new ArrayList<>(routines);
        sorted.sort(Comparator.comparingInt((Routine routine) -> routine.position)
            .thenComparing(routine -> routine.name, String.CASE_INSENSITIVE_ORDER));
        return sorted;
    }

    public static List<Routine> inCategory(List<Routine> routines, String categoryId)
    {
        return recorded(routines.stream().filter(routine -> java.util.Objects.equals(routine.categoryId, categoryId))
            .collect(Collectors.toList()));
    }

    public static boolean canMove(List<Routine> routines, List<RoutineCategory> categories, Routine moved,
        String categoryId, String targetId, boolean isSubroutineDestination)
    {
        if (moved == null || moved.isSubroutine != isSubroutineDestination || Objects.equals(moved.id, targetId))
        {
            return false;
        }
        if (categoryId != null && categories.stream().noneMatch(category ->
            Objects.equals(category.id, categoryId) && category.isAvailableFor(isSubroutineDestination)))
        {
            return false;
        }
        if (targetId == null)
        {
            return true;
        }
        return routines.stream().anyMatch(target -> Objects.equals(target.id, targetId)
            && target.isSubroutine == isSubroutineDestination && Objects.equals(target.categoryId, categoryId));
    }

    public static void move(List<Routine> routines, Routine moved, String categoryId, String targetId, boolean isAfter)
    {
        List<Routine> destination = inCategory(routines, categoryId);
        destination.remove(moved);
        int targetIndex = -1;
        for (int index = 0; index < destination.size(); index++)
        {
            if (destination.get(index).id.equals(targetId))
            {
                targetIndex = index;
                break;
            }
        }
        int insertionIndex = targetIndex < 0 ? destination.size() : targetIndex + (isAfter ? 1 : 0);
        moved.categoryId = categoryId;
        destination.add(insertionIndex, moved);
        for (int index = 0; index < destination.size(); index++)
        {
            destination.get(index).position = index;
        }
    }
}
