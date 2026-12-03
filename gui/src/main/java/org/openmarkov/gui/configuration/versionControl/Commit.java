package org.openmarkov.gui.configuration.versionControl;

import com.google.gson.reflect.TypeToken;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.logging.OpenMarkovLogger;
import org.openmarkov.gui.configuration.UserPreferences;
import org.openmarkov.gui.configuration.gson.GsonCommon;
import org.openmarkov.gui.license.LicenseHolder;
import org.openmarkov.java.initialization.Lazy;
import org.openmarkov.java.io.InputStreamUtils;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public record Commit(
        String sha,
        String message,
        String authorName,
        String authorEmail,
        Instant authoredAt,
        String commiterUserName,
        String committerFullName,
        String committerEmail,
        Instant committedAt,
        List<String> parentShas,
        boolean verified,
        String htmlUrl) {
    
    
    private static final Pattern TASK_PATTERN = Pattern.compile("(?ms)^\\[(?<CommitKind>[^\\r\\n\\]]+)\\]\\s*(?<CommitComment>.*?)(?=^\\[[^\\r\\n\\]]+\\]|\\z)");
    
    public Stream<Task> tasks() {
        return Commit.TASK_PATTERN.matcher(this.message)
                                  .results()
                                  .map(taskMatch -> new Task(this, taskMatch.group("CommitKind"), taskMatch.group("CommitComment")
                                                                                                           .trim()));
    }
    
    private static final Class<?> RESOURCE_RESOLVER;
    
    static {
        Class<?> resourceResolver = null;
        try {
            resourceResolver = Class.forName("org.openmarkov.full.OpenMarkov");
        } catch (ClassNotFoundException e) {
            OpenMarkovLogger.LOGGER.debug("The default commit resolver is not set to OpenMarkov's full module", e);
        }
        RESOURCE_RESOLVER = resourceResolver;
    }
    
    
    public static final Lazy<List<Commit>> ALL = Lazy.of(() -> {
        var commitHistory = InputStreamUtils.read(Commit.RESOURCE_RESOLVER.getResourceAsStream("/commits_history.json"));
        return GsonCommon.GSON.fromJson(commitHistory, new TypeToken<List<Commit>>() {
        });
    });
    
    public static final Lazy<@Nullable String> CURRENT_COMMIT_HASH = Lazy.of(() -> {
        if (Commit.RESOURCE_RESOLVER != null && Commit.RESOURCE_RESOLVER.getResourceAsStream("/workflow-commit.txt") instanceof InputStream is) {
            return org.openmarkov.java.io.InputStreamUtils.read(is).trim();
        }
        return null;
    });
    
    public static final Lazy<@Nullable Commit> CURRENT = Lazy.of(() -> {
        var hash = Commit.CURRENT_COMMIT_HASH.get();
        if (hash == null) {
            return null;
        }
        if (Commit.ALL.get()
                      .stream()
                      .filter(commit -> commit.sha.equalsIgnoreCase(hash))
                      .findFirst()
                      .orElse(null) instanceof Commit found) {
            return found;
        }
        return null;
    });
    
    public static final Lazy<@Nullable Commit> LAST = Lazy.of(() -> {
        var hash = UserPreferences.LAST_COMMIT.get();
        if (hash != null && Commit.ALL.get()
                                      .stream()
                                      .filter(commit -> commit.sha.equalsIgnoreCase(hash))
                                      .findFirst()
                                      .orElse(null) instanceof Commit found) {
            return found;
        }
        return null;
    });
    
}
