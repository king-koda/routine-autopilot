package com.routineautopilot.sharing;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCategory;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class RoutineShareCodec
{
    private static final String PREFIX = "RA1:";
    private static final String COLLECTION_PREFIX = "RA2:";
    private static final String COMPRESSED_PREFIX = "RA3:";
    private static final int MAX_ROUTINES = 500;
    private static final int MAX_SHARE_LENGTH = 2_000_000;
    private static final int MAX_STEPS = 5000;
    private static final int MAX_EXPANDED_BYTES = 32_000_000;

    public static String exportRoutine(Routine routine, Gson gson)
    {
        return exportCollection(java.util.Collections.singletonList(routine), java.util.Collections.emptyList(), gson);
    }

    static Routine importRoutine(String share, Gson gson)
    {
        if (share != null && share.trim().startsWith(COMPRESSED_PREFIX))
        {
            ImportedCollection imported = importCollection(share, gson);
            if (imported.routines.size() != 1)
            {
                throw new IllegalArgumentException("Expected one routine.");
            }
            return imported.routines.get(0);
        }
        if (share == null || share.length() > MAX_SHARE_LENGTH || !share.trim().startsWith(PREFIX))
        {
            throw new IllegalArgumentException("Invalid or unsupported routine share code.");
        }
        try
        {
            String encoded = share.trim().substring(PREFIX.length());
            String json = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            Routine routine = gson.fromJson(json, Routine.class);
            validateRoutine(routine);
            clearPersonalMetadata(routine);
            routine.id = UUID.randomUUID().toString();
            RoutineNormalizer.normalize(routine);
            if (routine.steps.isEmpty())
            {
                throw new IllegalArgumentException("The routine has no usable steps.");
            }
            return routine;
        }
        catch (JsonParseException | IllegalStateException exception)
        {
            throw new IllegalArgumentException("Invalid routine share code.", exception);
        }
    }

    static class SharedCollection
    {
        List<RoutineCategory> categories = new ArrayList<>();
        List<SharedRoutine> routines = new ArrayList<>();
    }

    static class SharedRoutine
    {
        String code;
        Routine routine;
        String categoryId;
        String sourceId;
    }

    public static class ImportedCollection
    {
        public final List<RoutineCategory> categories = new ArrayList<>();
        public final List<Routine> routines = new ArrayList<>();
    }

    public static String exportCollection(List<Routine> routines, List<RoutineCategory> categories, Gson gson)
    {
        if (routines.isEmpty() || routines.size() > MAX_ROUTINES)
        {
            throw new IllegalArgumentException("Select between 1 and 500 routines.");
        }
        SharedCollection collection = new SharedCollection();
        for (RoutineCategory category : categories)
        {
            if (routines.stream().anyMatch(routine -> category.id.equals(routine.categoryId)))
            {
                collection.categories.add(category);
            }
        }
        for (Routine routine : routines)
        {
            SharedRoutine shared = new SharedRoutine();
            shared.routine = gson.fromJson(gson.toJson(routine), Routine.class);
            clearPersonalMetadata(shared.routine);
            shared.categoryId = routine.categoryId;
            shared.sourceId = routine.id;
            collection.routines.add(shared);
        }
        String code = COMPRESSED_PREFIX + compress(gson.toJson(collection));
        if (code.length() > MAX_SHARE_LENGTH)
        {
            throw new IllegalArgumentException("This collection is too large to share in one code.");
        }
        return code;
    }

    public static ImportedCollection importCollection(String share, Gson gson)
    {
        ImportedCollection imported = new ImportedCollection();
        if (share != null && share.trim().startsWith(PREFIX))
        {
            Routine routine = importRoutine(share, gson);
            if (routine.steps.stream().anyMatch(step -> step.type == StepType.SUBROUTINE_LINK))
            {
                throw new IllegalArgumentException("Linked subroutines require a collection code.");
            }
            imported.routines.add(routine);
            return imported;
        }
        if (share == null || share.length() > MAX_SHARE_LENGTH
            || (!share.trim().startsWith(COLLECTION_PREFIX) && !share.trim().startsWith(COMPRESSED_PREFIX)))
        {
            throw new IllegalArgumentException("Invalid or unsupported collection code.");
        }
        try
        {
            String trimmed = share.trim();
            boolean isCompressed = trimmed.startsWith(COMPRESSED_PREFIX);
            String encoded = trimmed.substring(COLLECTION_PREFIX.length());
            String json = isCompressed ? decompress(encoded)
                : new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            SharedCollection collection = gson.fromJson(json, SharedCollection.class);
            if (collection == null || collection.routines == null || collection.categories == null
                || collection.routines.isEmpty() || collection.routines.size() > MAX_ROUTINES
                || collection.categories.size() > MAX_ROUTINES)
            {
                throw new IllegalArgumentException("Invalid routine collection.");
            }
            Map<String, String> categoryIds = new HashMap<>();
            for (RoutineCategory category : collection.categories)
            {
                if (category == null || category.id == null || categoryIds.containsKey(category.id)
                    || (category.name != null && category.name.length() > 200))
                {
                    throw new IllegalArgumentException("Invalid category in collection.");
                }
                String importedId = UUID.randomUUID().toString();
                categoryIds.put(category.id, importedId);
                category.id = importedId;
                if (category.selectedIcon() != null)
                {
                    category.icon = category.selectedIcon().name();
                }
                imported.categories.add(category);
            }
            Map<String, Routine> importedBySourceId = new HashMap<>();
            for (SharedRoutine shared : collection.routines)
            {
                if (shared == null)
                {
                    throw new IllegalArgumentException("Invalid routine in collection.");
                }
                if (!isCompressed && (shared.code == null || !shared.code.startsWith(PREFIX)))
                {
                    throw new IllegalArgumentException("Invalid legacy routine in collection.");
                }
                Routine routine = isCompressed ? prepareImportedRoutine(shared.routine) : importRoutine(shared.code, gson);
                if (shared.sourceId != null && importedBySourceId.put(shared.sourceId, routine) != null)
                {
                    throw new IllegalArgumentException("Duplicate routine identity in collection.");
                }
                routine.categoryId = categoryIds.get(shared.categoryId);
                routine.position = imported.routines.size();
                imported.routines.add(routine);
            }
            for (Routine routine : imported.routines)
            {
                for (RoutineStep step : routine.steps)
                {
                    if (step.type != StepType.SUBROUTINE_LINK)
                    {
                        continue;
                    }
                    Routine linked = importedBySourceId.get(step.linkedSubroutineId);
                    if (linked == null || !linked.isSubroutine)
                    {
                        throw new IllegalArgumentException("Missing linked subroutine in collection.");
                    }
                    step.linkedSubroutineId = linked.id;
                    step.linkedSubroutineName = linked.name;
                }
            }
            RoutineDependencies.includeLinkedSubroutines(imported.routines, imported.routines);
            return imported;
        }
        catch (JsonParseException | IllegalStateException exception)
        {
            throw new IllegalArgumentException("Invalid routine collection.", exception);
        }
    }

    private static Routine prepareImportedRoutine(Routine routine)
    {
        validateRoutine(routine);
        clearPersonalMetadata(routine);
        routine.id = UUID.randomUUID().toString();
        RoutineNormalizer.normalize(routine);
        if (routine.steps.isEmpty())
        {
            throw new IllegalArgumentException("The routine has no usable steps.");
        }
        return routine;
    }

    private static String compress(String json)
    {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_EXPANDED_BYTES)
        {
            throw new IllegalArgumentException("This collection is too large to share in one code.");
        }
        try
        {
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(compressed))
            {
                gzip.write(bytes);
            }
            return Base64.getEncoder().encodeToString(compressed.toByteArray());
        }
        catch (IOException exception)
        {
            throw new IllegalStateException("Could not compress the routine collection.", exception);
        }
    }

    private static String decompress(String encoded)
    {
        byte[] compressed = Base64.getDecoder().decode(encoded);
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed)))
        {
            ByteArrayOutputStream expanded = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = gzip.read(buffer)) != -1)
            {
                if (expanded.size() + read > MAX_EXPANDED_BYTES)
                {
                    throw new IllegalArgumentException("This routine collection is too large to import.");
                }
                expanded.write(buffer, 0, read);
            }
            return expanded.toString(StandardCharsets.UTF_8.name());
        }
        catch (IOException exception)
        {
            throw new IllegalArgumentException("Invalid compressed routine collection.", exception);
        }
    }

    private static void clearPersonalMetadata(Routine routine)
    {
        routine.id = null;
        routine.categoryId = null;
        routine.position = 0;
        routine.isFavourite = false;
        routine.isLooping = false;
        routine.isSuggestionEnabled = false;
        routine.isSuggestionSilenced = true;
        routine.isSuggestionConditionSetupPending = false;
        routine.usageCount = 0;
        routine.lastUsedAt = 0;
    }

    private static void validateRoutine(Routine routine)
    {
        if (routine == null || routine.name == null || routine.name.trim().isEmpty()
            || routine.name.length() > 200 || routine.steps == null
            || routine.steps.isEmpty() || routine.steps.size() > MAX_STEPS)
        {
            throw new IllegalArgumentException("Invalid routine name or steps.");
        }
        if (routine.suggestWhen != null && !routine.suggestWhen.isValid(0))
        {
            throw new IllegalArgumentException("Invalid routine suggestion condition.");
        }
        if (!com.routineautopilot.model.ConditionalBlocks.isBalanced(routine.steps))
        {
            throw new IllegalArgumentException("Unmatched IF or End IF.");
        }
        for (RoutineStep step : routine.steps)
        {
            if (step == null || step.type == null || !isValidPoint(step.location) || !isValidPoint(step.resultLocation))
            {
                throw new IllegalArgumentException("Invalid routine step.");
            }
            if (step.type == StepType.LOOP && (step.loopBackSteps < 1 || step.loopBackSteps > 5000
                || step.loopIterations < 0 || step.loopIterations > 9999))
            {
                throw new IllegalArgumentException("Invalid loop settings.");
            }
            if (step.type == StepType.WORLD_HOP && (step.targetWorld < 0 || step.targetWorld > 9999))
            {
                throw new IllegalArgumentException("Invalid target world.");
            }
            if ((step.condition != null && !step.condition.isValid(0))
                || ((step.type == StepType.WAIT_CONDITION || step.type == StepType.BRANCH_CONDITION || step.type == StepType.IF_CONDITION) && step.condition == null)
                || (step.type == StepType.BRANCH_CONDITION && (step.skipWhenFalse < 1 || step.skipWhenFalse > MAX_STEPS))
                || (step.type == StepType.WAIT_SECONDS && (step.waitSeconds < 1 || step.waitSeconds > 3600)))
            {
                throw new IllegalArgumentException("Invalid step condition or wait duration.");
            }
            if (step.route == null)
            {
                step.route = new java.util.ArrayList<>();
            }
            for (RoutePoint point : step.route)
            {
                if (point == null || !isValidPoint(point))
                {
                    throw new IllegalArgumentException("Invalid route location.");
                }
            }
            if (step.inventory == null)
            {
                step.inventory = new java.util.ArrayList<>();
            }
        }
        routine.name = routine.name.trim();
        if (routine.startingInventory == null)
        {
            routine.startingInventory = new java.util.ArrayList<>();
        }
        if (routine.startingEquipment == null)
        {
            routine.startingEquipment = new java.util.ArrayList<>();
        }
    }

    private static boolean isValidPoint(RoutePoint point)
    {
        return point == null || (point.plane >= 0 && point.plane <= 3 && point.x >= 0 && point.y >= 0);
    }
}
