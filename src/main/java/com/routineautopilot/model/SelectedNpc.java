package com.routineautopilot.model;

import com.routineautopilot.interaction.KillTargetMatcher;

public class SelectedNpc
{
    public final int id;
    public final String name;

    public SelectedNpc(int id, String name)
    {
        this.id = id;
        this.name = KillTargetMatcher.displayName(name);
    }
}
