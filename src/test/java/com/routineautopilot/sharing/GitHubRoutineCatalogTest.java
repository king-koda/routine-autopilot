package com.routineautopilot.sharing;

import com.google.gson.Gson;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.SavedImport;
import com.routineautopilot.model.StepType;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class GitHubRoutineCatalogTest
{
    @Test
    public void usesThePluginRepositoryForMarketplaceSubmissions()
    {
        assertEquals("king-koda/routine-autopilot", GitHubRoutineCatalog.REPOSITORY);
    }

    @Test
    public void extractsCodesFromIssueCodeBlocks()
    {
        String body = "## Sharing code\n\n```text\nRA1:YWJjZA==\n```\n";
        assertEquals("RA1:YWJjZA==", GitHubRoutineCatalog.extractShareCode(body));
        assertEquals("RA3:YWJjZA==", GitHubRoutineCatalog.extractShareCode("## Sharing code\n\nRA3:YWJjZA==\n"));
        assertEquals("RA3:YWJjZA==", GitHubRoutineCatalog.extractShareCode(
            "## Sharing code\n\n```text\nRA3:YWJjZA==```\n"));
        assertNull(GitHubRoutineCatalog.extractShareCode("RA3:YWJjZA==unexpected"));
        assertNull(GitHubRoutineCatalog.extractShareCode("No sharing code here"));
    }

    @Test
    public void filtersActivityAndRequirementsSeparately()
    {
        String body = "## Activity\nFarming\n## Requirements\nMagic level 45\n## Notes\nSlayer";
        assertTrue(GitHubRoutineCatalog.matchesSection(body, "Activity", "farming"));
        assertTrue(GitHubRoutineCatalog.matchesSection(body, "Requirements", "Magic"));
        assertFalse(GitHubRoutineCatalog.matchesSection(body, "Activity", "Slayer"));
        assertFalse(GitHubRoutineCatalog.matchesSection(body, "Requirements", "Farming"));
    }

    @Test
    public void matchesPartialWordsAcrossTitlesAndDescriptions()
    {
        GitHubRoutineCatalog.Submission submission = new GitHubRoutineCatalog.Submission();
        submission.title = "Hill Giant Routing Sample";
        submission.body = "## Activity\nCombat\n## Sharing code\nRA3:YWJjZA==";

        assertTrue(GitHubRoutineCatalog.matchesSearch(submission, "hil"));
        assertTrue(GitHubRoutineCatalog.matchesSearch(submission, "HILL comb"));
        assertFalse(GitHubRoutineCatalog.matchesSearch(submission, "hill farming"));
        assertFalse(GitHubRoutineCatalog.matchesSearch(submission, "YWJjZA"));
    }

    @Test
    public void omitsIssuesWithoutCodesAndReadsVotes()
    {
        String response = "{\"items\":["
            + "{\"number\":1,\"title\":\"Herbs\",\"body\":\"RA2:YWJjZA==\",\"repository_url\":\"https://api.github.com/repos/king-koda/routine-autopilot\",\"reactions\":{\"+1\":7}},"
            + "{\"number\":2,\"title\":\"Discussion\",\"body\":null}]}";
        List<GitHubRoutineCatalog.Submission> submissions = GitHubRoutineCatalog.parseSubmissions(response, new Gson());
        assertEquals(1, submissions.size());
        assertEquals(7, submissions.get(0).reactions.upvotes);
        assertEquals("RA2:YWJjZA==", submissions.get(0).code);
    }

    @Test
    public void excludesSubmissionsFromOtherRepositories()
    {
        String response = "{\"items\":[{\"number\":2,\"title\":\"Other\",\"body\":\"RA1:YWJjZA==\","
            + "\"repository_url\":\"https://api.github.com/repos/another/library\"}]}";
        assertTrue(GitHubRoutineCatalog.parseSubmissions(response, new Gson()).isEmpty());
    }

    @Test
    public void loadsCollectionPreviewWithoutSavingIt()
    {
        Gson gson = new Gson();
        Routine routine = new Routine();
        routine.name = "Farming";
        RoutineStep step = new RoutineStep();
        step.type = StepType.OTHER;
        routine.steps.add(step);
        String code = RoutineShareCodec.exportCollection(java.util.Collections.singletonList(routine),
            java.util.Collections.emptyList(), gson);
        SavedImport preview = new SavedImport();
        GitHubRoutineCatalog.MarketplaceEntry entry =
            new GitHubRoutineCatalog.MarketplaceEntry(preview, code, 1, 0);
        GitHubRoutineCatalog catalog = new GitHubRoutineCatalog(null, gson);
        java.util.concurrent.CompletableFuture<String> result = new java.util.concurrent.CompletableFuture<>();

        catalog.loadPreview(entry, result::complete);

        assertNull(result.join());
        assertEquals(1, preview.routines.size());
        assertEquals("Farming", preview.routines.get(0).name);
        assertEquals(1, preview.routines.get(0).steps.size());
    }

    @Test
    public void reportsInvalidPreviewCodes()
    {
        GitHubRoutineCatalog.MarketplaceEntry entry = new GitHubRoutineCatalog.MarketplaceEntry(
            new SavedImport(), "RA2:invalid", 1, 0);
        GitHubRoutineCatalog catalog = new GitHubRoutineCatalog(null, new Gson());
        java.util.concurrent.CompletableFuture<String> result = new java.util.concurrent.CompletableFuture<>();

        catalog.loadPreview(entry, result::complete);

        assertNotNull(result.join());
        assertTrue(entry.preview.routines.isEmpty());
    }
}
