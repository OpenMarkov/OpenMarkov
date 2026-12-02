package org.openmarkov.core.developmentStaticAnalysis;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Marks code that has been flagged for review, with the kinds of problem suspected, the related issues and a
 * description. The {@code PrintChecks} tool of {@code integrationTests} lists them.
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface ToCheck {
    
    ReasonKind[] reasonKind();
    
    int[] relatesToIssues() default {};
    
    String reasonDescription();
    
    /**
     * The kinds of problem a {@link ToCheck} can point at.
     */
    public enum ReasonKind {
        PROBABLE_BUG,
        BUG,
        CRITICAL_BUG,
        CODE_QUALITY,
        EXCEPTIONS_REWORK,
        USER_EXPERIENCE;
    }
    
}
