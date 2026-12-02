package org.openmarkov.java.staticAnalysis;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Marks a class that must be used instead of the classes in {@code value}: a test of {@code integrationTests} fails
 * when the code creates an object of one of those classes (or, if {@code includesInheritance} is true, of a subclass
 * of one) that is not an object of the annotated class.
 */
@Retention(RetentionPolicy.RUNTIME) public @interface SubstitutesClass {
    Class[] value();
    
    boolean includesInheritance();
}
