package org.openmarkov.core.developmentStaticAnalysis.mutability;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Leaves this field out of the fields that the <strong>interior</strong> immutability check reports, even if it is an
 * array or a field that can be reassigned. The check still walks into the type of the field, and reports the fields
 * of that type that stop it from being interior immutable.
 * <p>
 * For a field whose <em>reference</em> is the point — the exterior check — use
 * {@link ConsiderFieldAsExteriorImmutable}. Each annotation waives the check its own name refers to.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(java.lang.annotation.ElementType.FIELD)
public @interface ConsiderFieldAsInteriorImmutable {
}
