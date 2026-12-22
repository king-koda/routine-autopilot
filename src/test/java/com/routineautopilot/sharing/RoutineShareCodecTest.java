package com.routineautopilot.sharing;

import com.routineautopilot.model.RoutePoint;
import com.routineautopilot.model.RecordedItem;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCategory;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import com.google.gson.Gson;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class RoutineShareCodecTest
{
    private final Gson gson = new Gson();

    @Test
    public void compressesRepeatedInventorySnapshotsWithoutLosingThem()
    {
        Routine routine = new Routine();
        routine.name = "Repeated inventory";
        for (int index = 0; index < 21; index++)
        {
            RoutineStep step = new RoutineStep();
            step.type = StepType.OTHER;
            for (int item = 0; item < 28; item++)
            {
                step.inventory.add(new RecordedItem(1000 + item, item + 1));
            }
            routine.steps.add(step);
        }
        String code = RoutineShareCodec.exportRoutine(routine, gson);
        Routine imported = RoutineShareCodec.importRoutine(code, gson);

        assertTrue(code.startsWith("RA3:"));
        assertTrue(code.length() < gson.toJson(routine).length() / 4);
        assertEquals(21, imported.steps.size());
        assertEquals(28, imported.steps.get(20).inventory.size());
        assertEquals(1027, imported.steps.get(20).inventory.get(27).itemId);
        assertEquals(28, imported.steps.get(20).inventory.get(27).quantity);
    }

    @Test
    public void importsLegacySingleAndCollectionCodes()
    {
        Routine routine = new Routine();
        routine.name = "Legacy";
        RoutineStep step = new RoutineStep();
        step.type = StepType.OTHER;
        routine.steps.add(step);
        String single = "RA1:" + java.util.Base64.getEncoder().encodeToString(
            gson.toJson(routine).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        RoutineShareCodec.SharedRoutine entry = new RoutineShareCodec.SharedRoutine();
        entry.code = single;
        RoutineShareCodec.SharedCollection collection = new RoutineShareCodec.SharedCollection();
        collection.routines.add(entry);
        String multiple = "RA2:" + java.util.Base64.getEncoder().encodeToString(
            gson.toJson(collection).getBytes(java.nio.charset.StandardCharsets.UTF_8));

        assertEquals("Legacy", RoutineShareCodec.importCollection(single, gson).routines.get(0).name);
        assertEquals("Legacy", RoutineShareCodec.importCollection(multiple, gson).routines.get(0).name);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidCompressedCodes()
    {
        RoutineShareCodec.importCollection("RA3:YWJjZA==", gson);
    }

    @Test
    public void sharesSuggestionConditionsWithSuggestionsDisabled()
    {
        Routine routine = new Routine();
        routine.name = "Clue run";
        routine.isSuggestionEnabled = true;
        routine.suggestWhen = new RoutineCondition();
        routine.suggestWhen.kind = RoutineCondition.Kind.INVENTORY_CLUE_SCROLL;
        RoutineStep step = new RoutineStep();
        step.type = StepType.OTHER;
        routine.steps.add(step);

        Routine imported = RoutineShareCodec.importRoutine(RoutineShareCodec.exportRoutine(routine, gson), gson);

        assertEquals(RoutineCondition.Kind.INVENTORY_CLUE_SCROLL, imported.suggestWhen.kind);
        assertFalse(imported.isSuggestionEnabled);
        assertTrue(routine.isSuggestionEnabled);
    }

    @Test
    public void sharesStepsWithoutLocalHistoryOrIdentity()
    {
        Routine original = new Routine();
        original.id = "original";
        original.name = "Herb run";
        original.categoryId = "daily";
        original.isFavourite = true;
        original.usageCount = 4;
        RoutineStep walk = new RoutineStep();
        walk.type = StepType.WALK;
        walk.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        original.steps.add(walk);

        Routine imported = RoutineShareCodec.importRoutine(RoutineShareCodec.exportRoutine(original, gson), gson);

        assertNotEquals(original.id, imported.id);
        assertEquals(original.name, imported.name);
        assertTrue(imported.steps.get(0).location.matches(walk.location.toWorldPoint()));
        assertNull(imported.categoryId);
        assertFalse(imported.isFavourite);
        assertEquals(0, imported.usageCount);
    }

    @Test
    public void sharesMultipleRoutinesWithTheirCategory()
    {
        RoutineCategory category = new RoutineCategory();
        category.id = "local-category";
        category.name = "";
        category.icon = "FOLDER";

        Routine first = new Routine();
        first.name = "Herbs";
        first.categoryId = category.id;
        RoutineStep step = new RoutineStep();
        step.type = StepType.WALK;
        step.location = new RoutePoint(new WorldPoint(3200, 3200, 0));
        first.steps.add(step);
        Routine second = new Routine();
        second.name = "Birdhouses";
        second.categoryId = category.id;
        second.steps.add(step);

        String code = RoutineShareCodec.exportCollection(
            java.util.Arrays.asList(first, second), java.util.Collections.singletonList(category), gson);
        RoutineShareCodec.ImportedCollection imported = RoutineShareCodec.importCollection(code, gson);

        assertEquals(2, imported.routines.size());
        assertEquals(1, imported.categories.size());
        assertNotEquals(category.id, imported.categories.get(0).id);
        assertEquals(imported.categories.get(0).id, imported.routines.get(0).categoryId);
        assertEquals(imported.categories.get(0).id, imported.routines.get(1).categoryId);
        assertNotEquals(imported.routines.get(0).id, imported.routines.get(1).id);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidCodes()
    {
        RoutineShareCodec.importRoutine("RA1:not-valid-base64!", gson);
    }

    @Test
    public void preservesRoutineAndSubroutineTypesInMixedCollections()
    {
        Routine routine = new Routine();
        routine.name = "Daily run";
        RoutineStep routineStep = new RoutineStep();
        routineStep.type = StepType.WAIT_SECONDS;
        routineStep.waitSeconds = 2;
        routine.steps.add(routineStep);

        Routine subroutine = new Routine();
        subroutine.name = "Banking";
        subroutine.isSubroutine = true;
        RoutineStep subroutineStep = new RoutineStep();
        subroutineStep.type = StepType.WAIT_SECONDS;
        subroutineStep.waitSeconds = 3;
        subroutine.steps.add(subroutineStep);

        String code = RoutineShareCodec.exportCollection(
            java.util.Arrays.asList(routine, subroutine), java.util.Collections.emptyList(), gson);
        RoutineShareCodec.ImportedCollection imported = RoutineShareCodec.importCollection(code, gson);

        assertEquals(2, imported.routines.size());
        assertFalse(imported.routines.get(0).isSubroutine);
        assertTrue(imported.routines.get(1).isSubroutine);
        assertEquals("Daily run", imported.routines.get(0).name);
        assertEquals("Banking", imported.routines.get(1).name);
    }

    @Test
    public void preservesNameOnlyAndIconOnlyCategories()
    {
        RoutineCategory named = new RoutineCategory();
        named.id = "named";
        named.name = "Daily";
        RoutineCategory iconOnly = new RoutineCategory();
        iconOnly.id = "icon";
        iconOnly.name = "";
        iconOnly.icon = "FOLDER";
        Routine first = new Routine();
        first.name = "First";
        first.categoryId = named.id;
        Routine second = new Routine();
        second.name = "Second";
        second.categoryId = iconOnly.id;
        RoutineStep step = new RoutineStep();
        step.type = StepType.OTHER;
        first.steps.add(step);
        second.steps.add(step);

        String code = RoutineShareCodec.exportCollection(java.util.Arrays.asList(first, second),
            java.util.Arrays.asList(named, iconOnly), gson);
        java.util.List<RoutineCategory> categories = RoutineShareCodec.importCollection(code, gson).categories;

        assertTrue(categories.get(0).hasName());
        assertFalse(categories.get(0).hasIcon());
        assertFalse(categories.get(1).hasName());
        assertTrue(categories.get(1).hasIcon());
    }

    @Test
    public void preservesStructuredStepsWithoutSharingLocalLoopPreference()
    {
        Routine routine = new Routine();
        routine.name = "Conditional subroutine";
        routine.isSubroutine = true;
        routine.isLooping = true;

        RoutineStep ifStep = new RoutineStep();
        ifStep.type = StepType.IF_CONDITION;
        ifStep.condition = new RoutineCondition();
        ifStep.condition.kind = RoutineCondition.Kind.VARP;
        ifStep.condition.id = 12;
        routine.steps.add(ifStep);

        RoutineStep action = new RoutineStep();
        action.type = StepType.WAIT_SECONDS;
        action.waitSeconds = 3;
        routine.steps.add(action);

        RoutineStep end = new RoutineStep();
        end.type = StepType.END_IF;
        routine.steps.add(end);

        RoutineStep loop = new RoutineStep();
        loop.type = StepType.LOOP;
        loop.loopBackSteps = 3;
        loop.loopIterations = 4;
        routine.steps.add(loop);

        Routine imported = RoutineShareCodec.importRoutine(RoutineShareCodec.exportRoutine(routine, gson), gson);

        assertTrue(imported.isSubroutine);
        assertFalse(imported.isLooping);
        assertTrue(routine.isLooping);
        assertEquals(StepType.IF_CONDITION, imported.steps.get(0).type);
        assertEquals(12, imported.steps.get(0).condition.id);
        assertNotSame(ifStep.condition, imported.steps.get(0).condition);
        assertEquals(StepType.END_IF, imported.steps.get(2).type);
        assertEquals(3, imported.steps.get(3).loopBackSteps);
        assertEquals(4, imported.steps.get(3).loopIterations);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnbalancedConditionalBlocksFromSharedCodes()
    {
        Routine routine = new Routine();
        routine.name = "Incomplete block";
        RoutineStep ifStep = new RoutineStep();
        ifStep.type = StepType.IF_CONDITION;
        ifStep.condition = new RoutineCondition();
        ifStep.condition.kind = RoutineCondition.Kind.VARP;
        ifStep.condition.id = 12;
        routine.steps.add(ifStep);

        RoutineShareCodec.importRoutine(RoutineShareCodec.exportRoutine(routine, gson), gson);
    }
}
