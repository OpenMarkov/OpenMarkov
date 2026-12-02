/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io.database.plugin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation that marks a reader or a writer of case databases, with the format it handles, so that
 * {@link CaseDatabaseManager} finds it.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface CaseDatabaseFormat {
    /**
     * Returns the name of the format, such as {@code CSV}. The file choosers show the text with the key
     * {@code "FileExtension." + name + ".Description"}.
     */
    String name();
    
    /** Returns the extension of the files of the format, without the dot. */
    String extension();
}
