package com.routineautopilot.model;

import java.util.ArrayList;
import java.util.List;

public class Routine
{
    public String id;
    public String name;
    public boolean isFavourite;
    public boolean isSubroutine;
    public boolean isLooping;
    public RoutineCondition suggestWhen;
    public boolean isSuggestionEnabled;
    public boolean isSuggestionSilenced;
    public int usageCount;
    public long lastUsedAt;
    public String categoryId;
    public List<String> tags;
    public List<String> slayerTasks;
    public List<String> hunterRumours;
    public List<String> bountyTasks;
    public int position;
    public List<RecordedItem> startingInventory = new ArrayList<>();
    public List<RecordedItem> startingEquipment = new ArrayList<>();
    public List<RoutineStep> steps = new ArrayList<>();
}
