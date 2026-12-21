package com.routineautopilot.ui;

import java.util.List;

public class StepOrder
{
    public static <T> int move(List<T> steps, int sourceIndex, int insertionIndex)
    {
        if (sourceIndex < 0 || sourceIndex >= steps.size() || insertionIndex < 0 || insertionIndex > steps.size())
        {
            return -1;
        }
        int destinationIndex = insertionIndex > sourceIndex ? insertionIndex - 1 : insertionIndex;
        if (destinationIndex == sourceIndex)
        {
            return -1;
        }
        T step = steps.remove(sourceIndex);
        steps.add(destinationIndex, step);
        return destinationIndex;
    }
}
