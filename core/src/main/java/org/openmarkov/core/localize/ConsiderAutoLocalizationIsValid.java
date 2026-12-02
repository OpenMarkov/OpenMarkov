package org.openmarkov.core.localize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a type whose automatic localization the static analysis should take as valid.
 * <p>
 * It is read by the checks of {@code integrationTests}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ConsiderAutoLocalizationIsValid {
}
