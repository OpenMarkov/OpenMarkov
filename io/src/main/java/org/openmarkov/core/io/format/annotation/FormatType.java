/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io.format.annotation;

import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Gives the format that a reader or a writer of network files handles. The annotation does not make the class known: it
 * must also be added to the list {@link FormatManager#FORMAT_CLASSES}, the only place where the program looks.
 * @author mpalacios
 * @author carmenyago -- added the annotation type element {@code version}
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface FormatType {
    /**
     * Returns the name of the reader or the writer, such as {@code PGMXWriter0_2}.
     */
    String name();
    
    
    /**
     * Returns the extensions of the files that the class reads or writes, in lower case and without the dot.
     */
    String[] extensions();
    
    /**
     * Gets the file description that writes/reads the class.
     * It will be used as a string id for the file description to be shown in the GUI.
     * The string id will be built using the following pattern: {@code "FileExtension." + description + ".Description"}
     *
     * @return The format description
     */
    String description();
    
}
