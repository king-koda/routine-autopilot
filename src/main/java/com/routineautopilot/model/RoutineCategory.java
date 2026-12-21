package com.routineautopilot.model;

import com.routineautopilot.ui.SidebarIcon;

public class RoutineCategory
{
    public String id;
    public String name;
    public String icon;
    public int itemIconId = -1;
    public Boolean isSubroutineCategory;

    public boolean isAvailableFor(boolean isSubroutine)
    {
        return isSubroutineCategory == null || isSubroutineCategory == isSubroutine;
    }

    public String displayName()
    {
        return name == null || name.trim().isEmpty() ? "Unnamed category" : name;
    }

    public SidebarIcon.Symbol iconSymbol()
    {
        if (icon == null)
        {
            return SidebarIcon.Symbol.FOLDER;
        }
        try
        {
            return SidebarIcon.Symbol.valueOf(icon);
        }
        catch (IllegalArgumentException exception)
        {
            return SidebarIcon.Symbol.FOLDER;
        }
    }
}
