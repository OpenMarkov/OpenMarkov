/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io.database;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.exception.DatabaseWithoutCasesException;
import org.openmarkov.core.exception.EmptyDatabaseException;
import org.openmarkov.core.exception.ParsingSourceException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

/**
 * Reader of a database of cases from a file in one format. A new one carries the annotation
 * {@link org.openmarkov.core.io.database.plugin.CaseDatabaseFormat} and its class is added to the list
 * {@link org.openmarkov.core.io.database.plugin.CaseDatabaseManager#CASE_DATABASE_CLASSES}: the program does not search
 * for readers, it knows only those in that list. A test fails if an annotated class is missing from it.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
public interface CaseDatabaseReader {
    /**
     * Reads the database in {@code file}: a variable for each of its columns, and its cases.
     *
     * @throws ParsingSourceException if the file does not follow the format of this reader
     * @throws EmptyDatabaseException if the file has no cases
     */
    @NotNull CaseDatabase load(File file) throws IOException, ParsingSourceException, EmptyDatabaseException;

    /**
     * Returns the database read from the file, or refuses it when it has no cases, or when two of its columns carry
     * the same variable name: a case could not say which of the two it means.
     */
    static @NotNull CaseDatabase accepted(File file, @NotNull CaseDatabase database)
            throws ParsingSourceException.RepeatedVariableNames, DatabaseWithoutCasesException {
        if (database.getCases().length == 0) {
            throw new DatabaseWithoutCasesException(file.getName());
        }
        Set<String> namesSoFar = new HashSet<>();
        for (Variable variable : database.getVariables()) {
            if (!namesSoFar.add(variable.getName())) {
                throw new ParsingSourceException.RepeatedVariableNames(file.getName(), variable.getName());
            }
        }
        return database;
    }
}
