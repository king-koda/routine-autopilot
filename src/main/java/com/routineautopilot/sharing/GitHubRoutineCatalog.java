package com.routineautopilot.sharing;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.routineautopilot.model.SavedImport;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public @Singleton
class GitHubRoutineCatalog
{
    public static class MarketplaceEntry
    {
        public final SavedImport preview;
        public final String code;
        public final int issueNumber;
        public final int votes;

        MarketplaceEntry(SavedImport preview, String code, int issueNumber, int votes)
        {
            this.preview = preview;
            this.code = code;
            this.issueNumber = issueNumber;
            this.votes = votes;
        }
    }

    public interface MarketplaceListener
    {
        void onResults(List<MarketplaceEntry> entries, String error);
    }

    public void searchCollections(String searchText, String activity, String requirements, boolean isPopular,
        boolean forceRefresh, MarketplaceListener listener)
    {
        search(searchText, activity, requirements, isPopular, forceRefresh, (submissions, error) ->
            java.util.concurrent.CompletableFuture.runAsync(() ->
            {
                List<MarketplaceEntry> entries = new ArrayList<>();
                for (Submission submission : submissions)
                {
                    SavedImport preview = new SavedImport();
                    preview.id = "marketplace:" + submission.number;
                    preview.name = submission.title;
                    entries.add(new MarketplaceEntry(preview, submission.code, submission.number,
                        submission.reactions == null ? 0 : submission.reactions.upvotes));
                }
                listener.onResults(entries, error);
            }));
    }

    public void loadPreview(MarketplaceEntry entry, java.util.function.Consumer<String> listener)
    {
        java.util.concurrent.CompletableFuture.runAsync(() ->
        {
            try
            {
                RoutineShareCodec.ImportedCollection collection = RoutineShareCodec.importCollection(entry.code, gson);
                entry.preview.routines.addAll(collection.routines);
                entry.preview.categories.addAll(collection.categories);
                listener.accept(null);
            }
            catch (IllegalArgumentException exception)
            {
                listener.accept(exception.getMessage());
            }
        });
    }

    public static final String REPOSITORY = "king-koda/routine-autopilot";
    private static final long CACHE_DURATION_MS = 5 * 60 * 1000;
    private static final int MAX_RESPONSE_BYTES = 8_000_000;
    private static final Pattern SHARE_CODE = Pattern.compile(
        "(?m)^[\\t ]*(RA[123]:[A-Za-z0-9+/]+={0,2})[\\t ]*(?:`{3,})?[\\t ]*\\r?$");

    private final OkHttpClient http;
    private final Gson gson;
    private final Map<String, CachedResults> cache = new LinkedHashMap<String, CachedResults>(12, 0.75f, true)
    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedResults> eldest)
        {
            return size() > 12;
        }
    };

    @Inject
    GitHubRoutineCatalog(OkHttpClient http, Gson gson)
    {
        this.http = http;
        this.gson = gson;
    }

    interface ResultsListener
    {
        void onResults(List<Submission> submissions, String error);
    }

    static class Submission
    {
        int number;
        String title;
        String body;
        String repository_url;
        String updated_at;
        Reactions reactions;
        transient String code;
    }

    static class Reactions
    {
        @com.google.gson.annotations.SerializedName("+1")
        int upvotes;
    }

    private static class SearchResponse
    {
        List<Submission> items;
    }

    private static class CachedResults
    {
        final long createdAt = System.currentTimeMillis();
        final List<Submission> submissions;

        CachedResults(List<Submission> submissions)
        {
            this.submissions = submissions;
        }
    }

    static String extractShareCode(String body)
    {
        if (body == null)
        {
            return null;
        }
        Matcher matcher = SHARE_CODE.matcher(body);
        if (!matcher.find() || matcher.group(1).length() > 2_000_000)
        {
            return null;
        }
        return matcher.group(1);
    }

    static List<Submission> parseSubmissions(String json, Gson gson)
    {
        SearchResponse response = gson.fromJson(json, SearchResponse.class);
        List<Submission> submissions = new ArrayList<>();
        if (response == null || response.items == null)
        {
            return submissions;
        }
        for (Submission submission : response.items)
        {
            if (submission == null || submission.number <= 0 || submission.title == null
                || !("https://api.github.com/repos/" + REPOSITORY).equalsIgnoreCase(submission.repository_url))
            {
                continue;
            }
            submission.code = extractShareCode(submission.body);
            if (submission.code != null)
            {
                submissions.add(submission);
            }
        }
        return submissions;
    }

    private static String searchWords(String text)
    {
        if (text == null)
        {
            return "";
        }
        String words = text.replaceAll("[^A-Za-z0-9 ]", " ").trim();
        return words.substring(0, Math.min(words.length(), 100));
    }

    static boolean matchesSection(String body, String heading, String searchText)
    {
        if (searchText == null || searchText.trim().isEmpty())
        {
            return true;
        }
        if (body == null)
        {
            return false;
        }
        Pattern section = Pattern.compile("(?ims)^#{1,6}\\s+" + Pattern.quote(heading)
            + "\\s*\\r?\\n(.*?)(?=^#{1,6}\\s|\\z)");
        Matcher matcher = section.matcher(body);
        return matcher.find() && matcher.group(1).toLowerCase(java.util.Locale.ROOT)
            .contains(searchText.trim().toLowerCase(java.util.Locale.ROOT));
    }

    void search(String searchText, String activity, String requirements,
        boolean isPopular, boolean forceRefresh, ResultsListener listener)
    {
        String query = "repo:" + REPOSITORY + " is:issue label:routine-share";
        for (String term : new String[]{searchText, activity, requirements})
        {
            String words = searchWords(term);
            if (!words.isEmpty())
            {
                query += " " + words;
            }
        }
        HttpUrl url = new HttpUrl.Builder().scheme("https").host("api.github.com")
            .addPathSegments("search/issues")
            .addQueryParameter("q", query)
            .addQueryParameter("sort", isPopular ? "reactions-+1" : "created")
            .addQueryParameter("order", "desc")
            .addQueryParameter("per_page", "30")
            .build();
        String cacheKey = url + "|" + activity + "|" + requirements;
        synchronized (cache)
        {
            CachedResults cached = cache.get(cacheKey);
            if (!forceRefresh && cached != null && System.currentTimeMillis() - cached.createdAt < CACHE_DURATION_MS)
            {
                listener.onResults(cached.submissions, null);
                return;
            }
        }
        Request request = new Request.Builder().url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "RoutineAutopilot")
            .build();
        http.newCall(request).enqueue(new Callback()
        {
            @Override
            public void onFailure(Call call, IOException exception)
            {
                listener.onResults(new ArrayList<>(), "Could not connect to GitHub. Check your connection and try again.");
            }

            @Override
            public void onResponse(Call call, Response response)
            {
                try (Response closedResponse = response)
                {
                    if (response.code() == 403 || response.code() == 429)
                    {
                        listener.onResults(new ArrayList<>(), "GitHub denied or rate-limited the request. Try again later.");
                        return;
                    }
                    if (!response.isSuccessful() || response.body() == null)
                    {
                        listener.onResults(new ArrayList<>(), "GitHub returned HTTP " + response.code() + ".");
                        return;
                    }
                    try (InputStream body = response.body().byteStream())
                    {
                        byte[] bytes = body.readNBytes(MAX_RESPONSE_BYTES + 1);
                        if (bytes.length > MAX_RESPONSE_BYTES)
                        {
                            listener.onResults(new ArrayList<>(), "GitHub returned too much data. Narrow your search.");
                            return;
                        }
                        List<Submission> submissions = parseSubmissions(new String(bytes, StandardCharsets.UTF_8), gson);
                        submissions.removeIf(submission -> !matchesSection(submission.body, "Activity", activity)
                            || !matchesSection(submission.body, "Requirements", requirements));
                        synchronized (cache)
                        {
                            cache.put(cacheKey, new CachedResults(submissions));
                        }
                        listener.onResults(submissions, null);
                    }
                }
                catch (IOException | JsonParseException exception)
                {
                    listener.onResults(new ArrayList<>(), "Could not read the GitHub response.");
                }
            }
        });
    }
}
