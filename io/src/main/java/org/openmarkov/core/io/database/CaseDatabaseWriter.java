/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io.database;

import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.model.database.CaseDatabase;

import java.io.File;
import java.io.IOException;


/**
 * Writer of a database of cases to a file in one format. A new one carries the annotation
 * {@link org.openmarkov.core.io.database.plugin.CaseDatabaseFormat} and its class is added to the list
 * {@link org.openmarkov.core.io.database.plugin.CaseDatabaseManager#CASE_DATABASE_CLASSES}: the program does not search
 * for writers, it knows only those in that list. A test fails if an annotated class is missing from it.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
public interface CaseDatabaseWriter {
    /** Writes {@code database} to {@code file}, replacing what the file had. */
    void save(File file, CaseDatabase database) throws IOException;
    
}
