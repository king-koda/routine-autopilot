package com.routineautopilot.playback;

public final class LoopProgress
{
    public final int startIndex;
    public final int endIndex;
    public final int currentPass;
    public final int totalPasses;

    LoopProgress(int startIndex, int endIndex, int currentPass, int totalPasses)
    {
        this.startIndex = startIndex;
        this.endIndex = endIndex;
        this.currentPass = currentPass;
        this.totalPasses = totalPasses;
    }
}
