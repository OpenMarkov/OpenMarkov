package org.openmarkov.deployment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.openmarkov.gui.configuration.gson.GsonCommon;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;

/**
 * Fetches every commit (with metadata) of a branch using the GitHub REST API.
 * Requires com.fasterxml.jackson.core:jackson-databind.
 */
public final class GitHubCommits {
    
    public record CommitInfo(
            String sha,
            String message,
            String authorName,
            String authorEmail,
            Instant authoredAt,
            String authorLogin,        // GitHub username, may be null
            String committerName,
            String committerEmail,
            Instant committedAt,
            List<String> parentShas,
            boolean verified,
            String htmlUrl) {
    }
    
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern NEXT_LINK = Pattern.compile("<([^>]+)>;\\s*rel=\"next\"");
    
    /**
     * @param token GitHub personal access token (nullable). Without it you are
     *              limited to 60 requests/hour; with it, 5000/hour.
     */
    public static List<CommitInfo> fetchCommits(String owner, String repo, String branch, String token)
            throws IOException, InterruptedException {
        
        var commits = new ArrayList<CommitInfo>();
        String url = "https://api.github.com/repos/%s/%s/commits?sha=%s&per_page=100"
                .formatted(owner, repo, URLEncoder.encode(branch, StandardCharsets.UTF_8));
        
        while (url != null) {
            var request = HttpRequest.newBuilder(URI.create(url))
                                     .header("Accept", "application/vnd.github+json")
                                     .header("X-GitHub-Api-Version", "2022-11-28");
            if (token != null && !token.isBlank()) {
                request.header("Authorization", "Bearer " + token);
            }
            
            var response = HTTP.send(request.build(), BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IOException("GitHub API returned %d: %s"
                                              .formatted(response.statusCode(), response.body()));
            }
            
            for (JsonNode node : MAPPER.readTree(response.body())) {
                commits.add(parse(node));
            }
            
            // Pagination: follow the Link header's rel="next"
            url = response.headers().firstValue("Link")
                          .map(NEXT_LINK::matcher)
                          .filter(Matcher::find)
                          .map(m -> m.group(1))
                          .orElse(null);
        }
        return commits;
    }
    
    private static CommitInfo parse(JsonNode n) {
        JsonNode c = n.path("commit");
        JsonNode author = c.path("author");
        JsonNode committer = c.path("committer");
        
        List<String> parents = StreamSupport.stream(n.path("parents").spliterator(), false)
                                            .map(p -> p.path("sha").asText())
                                            .toList();
        
        return new CommitInfo(
                n.path("sha").asText(),
                c.path("message").asText(),
                author.path("name").asText(null),
                author.path("email").asText(null),
                Instant.parse(author.path("date").asText()),
                n.path("author").path("login").asText(null),
                committer.path("name").asText(null),
                committer.path("email").asText(null),
                Instant.parse(committer.path("date").asText()),
                parents,
                c.path("verification").path("verified").asBoolean(false),
                n.path("html_url").asText());
    }
    
    public static void main(String[] args) throws Exception {
        var commits = fetchCommits("OpenMarkov", "OpenMarkov", "development", System.getenv("GITHUB_TOKEN"));
        Files.writeString(Path.of("full", "src", "main", "resources", "commits_history.json"),
                          GsonCommon.GSON.toJson(commits));
    }
}