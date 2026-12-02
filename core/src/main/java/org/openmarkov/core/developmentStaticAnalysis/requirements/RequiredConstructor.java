package org.openmarkov.core.developmentStaticAnalysis.requirements;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A constructor required by {@link ImplementationRequirements}, given by the types of its parameters.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RequiredConstructor {
    Class[] value();
}
