package com.routineautopilot.activities;

public enum ActivityType
{
    HUNTER_RUMOUR("Hunter rumour"),
    SAILING_BOUNTY("Sailing bounty");

    public final String label;

    ActivityType(String label)
    {
        this.label = label;
    }
}
