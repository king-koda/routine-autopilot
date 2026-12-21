package com.routineautopilot.sharing;

import com.google.gson.Gson;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class GitHubRoutineCatalogTest
{
    @Test
    public void acceptsOnlyRepositoryNames()
    {
        assertTrue(GitHubRoutineCatalog.isValidRepository("player/routine-library"));
        assertFalse(GitHubRoutineCatalog.isValidRepository("https://github.com/player/library"));
        assertFalse(GitHubRoutineCatalog.isValidRepository("player/.."));
        assertFalse(GitHubRoutineCatalog.isValidRepository("player/library?query"));
    }

    @Test
    public void extractsCodesFromIssueCodeBlocks()
    {
        String body = "## Sharing code\n\n```text\nRA1:YWJjZA==\n```\n";
        assertEquals("RA1:YWJjZA==", GitHubRoutineCatalog.extractShareCode(body));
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
    public void omitsIssuesWithoutCodesAndReadsVotes()
    {
        String response = "{\"items\":["
            + "{\"number\":1,\"title\":\"Herbs\",\"body\":\"RA2:YWJjZA==\",\"reactions\":{\"+1\":7}},"
            + "{\"number\":2,\"title\":\"Discussion\",\"body\":null}]}";
        List<GitHubRoutineCatalog.Submission> submissions = GitHubRoutineCatalog.parseSubmissions(response, new Gson());
        assertEquals(1, submissions.size());
        assertEquals(7, submissions.get(0).reactions.upvotes);
        assertEquals("RA2:YWJjZA==", submissions.get(0).code);
    }
}
