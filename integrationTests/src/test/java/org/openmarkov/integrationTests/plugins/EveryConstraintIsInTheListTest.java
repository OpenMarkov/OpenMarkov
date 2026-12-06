/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.plugins;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.constraint.ConstraintManager;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.constraint.annotation.Constraint;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.plugin.PluginSearch;

import java.security.CodeSource;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every class of the program annotated with {@link Constraint} is in the list of {@link ConstraintManager}, and the
 * list holds nothing else.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryConstraintIsInTheListTest {

    /** Whether {@code aClass} comes from the compiled tests of a module rather than from the program. */
    static boolean isATestClass(Class<?> aClass) {
        CodeSource source = aClass.getProtectionDomain().getCodeSource();
        return source != null && source.getLocation().getPath().replace('\\', '/').contains("/test-classes");
    }

    @Test void theListHasEveryAnnotatedConstraint() {
        Set<String> annotated = PluginSearch.init().annotatedWith(Constraint.class).childrenOf(PNConstraint.class)
                                            .stream()
                                            .filter(constraint -> !isATestClass(constraint))
                                            .map(Class::getName)
                                            .collect(Collectors.toCollection(TreeSet::new));
        Set<String> listed = ConstraintManager.findAllConstraints().map(Class::getName)
                                              .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(annotated, listed);
    }
}
