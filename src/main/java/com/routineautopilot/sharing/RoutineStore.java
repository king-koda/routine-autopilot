package com.routineautopilot.sharing;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCategory;
import com.routineautopilot.model.SavedImport;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.client.config.ConfigManager;

public class RoutineStore
{
    private static final String GROUP = "routineautopilot";
    private static final String KEY = "routines";
    private static final String CATEGORY_KEY = "categories";
    private static final String IMPORT_KEY = "savedImports";
    private final ConfigManager configManager;
    private final Gson gson;
    private String displayedRoutineConfiguration;
    private List<Routine> displayedRoutines;

    public RoutineStore(ConfigManager configManager, Gson gson)
    {
        this.configManager = configManager;
        this.gson = gson;
    }

    public List<Routine> load()
    {
        String savedRoutines = configManager.getConfiguration(GROUP, KEY);
        return parseRoutines(savedRoutines);
    }

    public synchronized List<Routine> loadForDisplay()
    {
        String savedRoutines = configManager.getConfiguration(GROUP, KEY);
        if (displayedRoutines == null || !java.util.Objects.equals(displayedRoutineConfiguration, savedRoutines))
        {
            displayedRoutines = parseRoutines(savedRoutines);
            displayedRoutineConfiguration = savedRoutines;
        }
        return displayedRoutines;
    }

    private List<Routine> parseRoutines(String savedRoutines)
    {
        if (savedRoutines == null || savedRoutines.isEmpty())
        {
            return new ArrayList<>();
        }
        Routine[] routines = gson.fromJson(savedRoutines, Routine[].class);
        if (routines == null)
        {
            return new ArrayList<>();
        }
        for (Routine routine : routines)
        {
            RoutineNormalizer.normalize(routine);
        }
        return new ArrayList<>(Arrays.asList(routines));
    }

    public void save(List<Routine> routines)
    {
        configManager.setConfiguration(GROUP, KEY, gson.toJson(routines));
    }

    public List<RoutineCategory> loadCategories()
    {
        String savedCategories = configManager.getConfiguration(GROUP, CATEGORY_KEY);
        if (savedCategories == null || savedCategories.isEmpty())
        {
            return new ArrayList<>();
        }
        RoutineCategory[] categories = gson.fromJson(savedCategories, RoutineCategory[].class);
        return categories == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(categories));
    }

    public void saveCategories(List<RoutineCategory> categories)
    {
        configManager.setConfiguration(GROUP, CATEGORY_KEY, gson.toJson(categories));
    }

    public List<SavedImport> loadImports()
    {
        String savedImports = configManager.getConfiguration(GROUP, IMPORT_KEY);
        if (savedImports == null || savedImports.isEmpty())
        {
            return new ArrayList<>();
        }
        SavedImport[] imports = gson.fromJson(savedImports, SavedImport[].class);
        return imports == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(imports));
    }

    public void saveImports(List<SavedImport> imports)
    {
        configManager.setConfiguration(GROUP, IMPORT_KEY, gson.toJson(imports));
    }
}
