package com.routineautopilot.slayer;

public class SlayerTaskWait
{
    private int activeTaskId = -1;
    private int completedTasks;
    private int completedWildernessTasks;

    public boolean observe(int remaining, int taskId, int completed, int wildernessCompleted)
    {
        if (remaining > 0)
        {
            if (activeTaskId != taskId)
            {
                activeTaskId = taskId;
                completedTasks = completed;
                completedWildernessTasks = wildernessCompleted;
            }
            return false;
        }
        return activeTaskId >= 0 && (completed != completedTasks || wildernessCompleted != completedWildernessTasks);
    }

    public void reset()
    {
        activeTaskId = -1;
    }
}
