/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ScanResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * No class of the package of the constraints uses a class of the packages of the edits. What both share, such as the
 * kinds of change, is in the package of the constraints.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
class TheConstraintsDoNotDependOnTheEditsTest {

    private static final String CONSTRAINTS = PNConstraint.class.getPackageName();
    private static final String EDITS = "org.openmarkov.core.action";

    private static boolean isIn(String thePackage, ClassInfo aClass) {
        return (aClass.getPackageName() + ".").startsWith(thePackage + ".");
    }

    private static boolean isOfTheProgram(ClassInfo aClass) {
        return !String.valueOf(aClass.getClasspathElementURI()).contains("/test-classes");
    }

    @Test void noConstraintUsesAClassOfTheEdits() {
        Set<String> uses = new TreeSet<>();
        boolean editsUseConstraints = false;
        try (ScanResult scan = new ClassGraph().enableInterClassDependencies().ignoreClassVisibility()
                                               .acceptPackages(CONSTRAINTS, EDITS).scan()) {
            for (ClassInfo aClass : scan.getAllClasses()) {
                if (!isOfTheProgram(aClass)) {
                    continue;
                }
                for (ClassInfo used : aClass.getClassDependencies()) {
                    if (isIn(CONSTRAINTS, aClass) && isIn(EDITS, used)) {
                        uses.add(aClass.getSimpleName() + " uses " + used.getName());
                    }
                    editsUseConstraints |= aClass.getName().equals(PNEdit.class.getName()) && isIn(CONSTRAINTS, used);
                }
            }
        }
        assertTrue(editsUseConstraints, "the scan has to see that PNEdit uses the constraints");
        assertEquals(Set.of(), uses);
    }
}
