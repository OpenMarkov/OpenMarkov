/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Readers and writers of case databases in Excel ({@code .xlsx} and {@code .xls}) and CSV files.
 *
 * <p>In each file the first row has the names of the variables and each of the other rows is a case.
 * {@link ExcelDataBaseIO} handles {@code .xlsx}, {@link OldExcelDataBaseIO} extends it to {@code .xls}, and
 * {@link CSVDataBaseIO} handles CSV (comma-separated values). Each class is annotated with
 * {@link org.openmarkov.core.io.database.plugin.CaseDatabaseFormat}, so that
 * {@link org.openmarkov.core.io.database.plugin.CaseDatabaseManager} finds it by the extension of the file.
 */
package org.openmarkov.io.database.excel;
