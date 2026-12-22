package com.routineautopilot.model;

import java.util.List;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.IntConsumer;

public class LoopRangeEdits
{
    public static boolean canAddLoop(List<RoutineStep> steps, int startIndex, int endIndex)
    {
        if (startIndex < 0 || endIndex < startIndex || endIndex >= steps.size())
        {
            return false;
        }
        for (int markerIndex = 0; markerIndex < steps.size(); markerIndex++)
        {
            RoutineStep marker = steps.get(markerIndex);
            if (marker.type != StepType.LOOP || marker.loopBackSteps < 1 || marker.loopBackSteps > markerIndex)
            {
                continue;
            }
            int existingStart = markerIndex - marker.loopBackSteps;
            if (startIndex == existingStart || startIndex == markerIndex)
            {
                return false;
            }
            boolean startsInsideAndEndsOutside = startIndex > existingStart && startIndex < markerIndex
                && endIndex >= markerIndex;
            boolean startsOutsideAndEndsInside = startIndex < existingStart && endIndex >= existingStart
                && endIndex < markerIndex;
            if (startsInsideAndEndsOutside || startsOutsideAndEndsInside)
            {
                return false;
            }
        }
        return true;
    }

    public static void insertSteps(List<RoutineStep> steps, int insertionIndex, List<RoutineStep> insertedSteps)
    {
        if (insertedSteps.isEmpty())
        {
            return;
        }
        // Keep existing loop starts fixed when inserting inside their ranges.
        for (int markerIndex = 0; markerIndex < steps.size(); markerIndex++)
        {
            RoutineStep marker = steps.get(markerIndex);
            if (marker.type != StepType.LOOP || marker.loopBackSteps < 1 || marker.loopBackSteps > markerIndex)
            {
                continue;
            }
            int startIndex = markerIndex - marker.loopBackSteps;
            if (insertionIndex > startIndex && insertionIndex <= markerIndex)
            {
                marker.loopBackSteps += insertedSteps.size();
            }
        }
        steps.addAll(insertionIndex, insertedSteps);
    }

    public static void removeStepAndEmptyLoops(List<RoutineStep> steps, int removalIndex, IntConsumer onRemoved)
    {
        List<RoutineStep> emptyLoops = new ArrayList<>();
        for (int markerIndex = removalIndex + 1; markerIndex < steps.size(); markerIndex++)
        {
            RoutineStep marker = steps.get(markerIndex);
            if (marker.type != StepType.LOOP || marker.loopBackSteps < 1 || marker.loopBackSteps > markerIndex)
            {
                continue;
            }
            int startIndex = markerIndex - marker.loopBackSteps;
            if (removalIndex >= startIndex)
            {
                marker.loopBackSteps--;
                if (marker.loopBackSteps == 0)
                {
                    emptyLoops.add(marker);
                }
            }
        }
        steps.remove(removalIndex);
        onRemoved.accept(removalIndex);
        for (RoutineStep emptyLoop : emptyLoops)
        {
            int markerIndex = steps.indexOf(emptyLoop);
            if (markerIndex >= 0)
            {
                removeStepAndEmptyLoops(steps, markerIndex, onRemoved);
            }
        }
    }

    public static boolean preserveLoopStartsAfterReorder(List<RoutineStep> original, List<RoutineStep> reordered)
    {
        Map<RoutineStep, Integer> updatedDistances = new IdentityHashMap<>();
        List<int[]> ranges = new ArrayList<>();
        for (int markerIndex = 0; markerIndex < original.size(); markerIndex++)
        {
            RoutineStep marker = original.get(markerIndex);
            if (marker.type != StepType.LOOP || marker.loopBackSteps < 1 || marker.loopBackSteps > markerIndex)
            {
                continue;
            }
            RoutineStep start = original.get(markerIndex - marker.loopBackSteps);
            int newStart = reordered.indexOf(start);
            int newMarker = reordered.indexOf(marker);
            if (newStart < 0 || newMarker <= newStart)
            {
                return false;
            }
            for (int[] range : ranges)
            {
                boolean crossesForward = newStart < range[0] && range[0] < newMarker && newMarker < range[1];
                boolean crossesBackward = range[0] < newStart && newStart < range[1] && range[1] < newMarker;
                if (crossesForward || crossesBackward)
                {
                    return false;
                }
            }
            ranges.add(new int[]{newStart, newMarker});
            updatedDistances.put(marker, newMarker - newStart);
        }
        updatedDistances.forEach((marker, distance) -> marker.loopBackSteps = distance);
        return true;
    }
}
