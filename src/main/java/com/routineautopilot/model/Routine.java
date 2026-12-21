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
    public SuggestionTrigger suggestionTrigger;
    public boolean isSuggestionConditionSetupPending;
    public RoutineCondition suggestWhen;

    public enum SuggestionTrigger
    {
        NEVER("Never auto suggest"),
        FIRST_ACTION("On first recorded action"),
        CONDITION("On condition");

        private final String label;

        SuggestionTrigger(String label)
        {
            this.label = label;
        }

        @Override
        public String toString()
        {
            return label;
        }
    }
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
