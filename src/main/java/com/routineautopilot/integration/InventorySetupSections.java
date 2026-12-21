package com.routineautopilot.integration;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InventorySetupSections
{
    private static class Section
    {
        String name;
        List<String> setups;
    }

    public static Map<String, String> categoriesBySetup(String sectionsJson, Gson gson)
    {
        Map<String, String> categories = new LinkedHashMap<>();
        if (sectionsJson == null || sectionsJson.isEmpty())
        {
            return categories;
        }
        try
        {
            Section[] sections = gson.fromJson(sectionsJson, Section[].class);
            if (sections == null)
            {
                return categories;
            }
            for (Section section : sections)
            {
                if (section == null || section.name == null || section.name.trim().isEmpty() || section.setups == null)
                {
                    continue;
                }
                for (String setup : section.setups)
                {
                    categories.putIfAbsent(setup, section.name);
                }
            }
        }
        catch (JsonParseException exception)
        {
            categories.clear();
        }
        return categories;
    }
}
