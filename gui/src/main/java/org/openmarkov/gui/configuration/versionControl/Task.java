package org.openmarkov.gui.configuration.versionControl;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class Task {
    
    public final Commit commitInfo;
    public final String message;
    public final List<String> rawKinds;
    public final Set<Kind> kinds;
    
    Task(Commit commitInfo, String kinds, String message) {
        this.commitInfo = commitInfo;
        this.message = message;
        this.rawKinds = Arrays.stream(kinds.split(",")).map(String::trim).toList();
        this.kinds = Arrays.stream(Kind.values())
                           .filter(kind -> this.rawKinds.stream().anyMatch(kind::isAssignableFrom))
                           .collect(Collectors.toUnmodifiableSet());
    }
    
    
    public enum Kind {
        UI,
        UX,
        FEATURE,
        BUGFIX;
        
        public boolean isAssignableFrom(String concept) {
            return this.name().equalsIgnoreCase(concept);
        }
    }
}
