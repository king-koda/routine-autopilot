package com.routineautopilot.model;

import java.util.ArrayList;
import java.util.List;

public class SavedImport
{
    public String id;
    public String name;
    public boolean isFavourite;
    public int usageCount;
    public long createdAt;
    public long lastUsedAt;
    public List<Routine> routines = new ArrayList<>();
    public List<RoutineCategory> categories = new ArrayList<>();
}
