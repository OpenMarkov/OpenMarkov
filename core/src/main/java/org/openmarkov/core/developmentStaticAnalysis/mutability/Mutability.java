package org.openmarkov.core.developmentStaticAnalysis.mutability;

import java.lang.reflect.Field;

/**
 * The verdict on a class: which of its fields stop it from being immutable, of the kind being checked.
 *
 * @param nonFinalFields the fields that stop it, or {@code null} when nothing does — which is what
 *                       {@link #isImmutable()} reads. For the interior check they are the fields that check finds,
 *                       in the class and in the types of its fields, and not only the fields that are not final.
 */
public record Mutability(Field[] nonFinalFields) {
    public boolean isImmutable() {
        return this.nonFinalFields == null;
    }
    
    public boolean isMutable() {
        return !this.isImmutable();
    }
    
    public static Mutability immutable() {
        return new Mutability(null);
    }
}