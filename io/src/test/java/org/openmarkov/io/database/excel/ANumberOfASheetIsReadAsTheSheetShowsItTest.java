/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.database.excel;

import org.apache.poi.hssf.record.DateWindow1904Record;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The number or the date of a cell is read as the sheet shows it: a number of many digits with all of them, a date
 * with the format of its cell, and a decimal with the digits of that format.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANumberOfASheetIsReadAsTheSheetShowsItTest {

    @TempDir Path folder;

    private interface Content {
        void fill(Workbook workbook, Sheet sheet);
    }

    private static ExcelDataBaseIO reader(String extension) {
        return extension.equals("xlsx") ? new ExcelDataBaseIO() : new OldExcelDataBaseIO();
    }

    /** What is read from a sheet with the title X in A1 and whatever {@code content} puts under it. */
    private List<String> read(String extension, Content content) throws Exception {
        File file = folder.resolve("cases." + extension).toFile();
        try (Workbook workbook = extension.equals("xlsx") ? new XSSFWorkbook() : new HSSFWorkbook();
             FileOutputStream out = new FileOutputStream(file)) {
            Sheet sheet = workbook.createSheet("cases");
            sheet.createRow(0).createCell(0).setCellValue("X");
            content.fill(workbook, sheet);
            workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
            workbook.write(out);
        }
        CaseDatabase database = reader(extension).load(file);
        Variable x = database.getVariables().getFirst();
        List<String> values = new ArrayList<>();
        for (int[] aCase : database.getCases()) {
            values.add(x.getStateName(aCase[0]));
        }
        return values;
    }

    private static Cell cell(Sheet sheet, int row) {
        return sheet.createRow(row).createCell(0);
    }

    private static CellStyle format(Workbook workbook, String format) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat(format));
        return style;
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void numbersOfManyDigitsKeepThemAll(String extension) throws Exception {
        assertEquals(List.of("600123456", "3000000000", "4000000000", "-5000000000", "12345678901234", "-7", "0"),
                     read(extension, (workbook, sheet) -> {
                         double[] numbers = { 600123456, 3000000000.0, 4000000000.0, -5000000000.0, 12345678901234.0,
                                              -7, 0 };
                         for (int i = 0; i < numbers.length; i++) {
                             cell(sheet, i + 1).setCellValue(numbers[i]);
                         }
                     }));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aDateIsReadWithTheFormatOfItsCell(String extension) throws Exception {
        assertEquals(List.of("15/01/2024", "2024-01-16"), read(extension, (workbook, sheet) -> {
            Cell first = cell(sheet, 1);
            first.setCellValue(LocalDate.of(2024, 1, 15));
            first.setCellStyle(format(workbook, "dd/mm/yyyy"));
            Cell second = cell(sheet, 2);
            second.setCellValue(LocalDate.of(2024, 1, 16));
            second.setCellStyle(format(workbook, "yyyy-mm-dd"));
        }));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aComputedDecimalIsTheSameStateAsTheOneWritten(String extension) throws Exception {
        assertEquals(List.of("0.3", "0.3", "0.25", "1.5"), read(extension, (workbook, sheet) -> {
            cell(sheet, 1).setCellFormula("0.1+0.2");
            cell(sheet, 2).setCellValue(0.3);
            cell(sheet, 3).setCellValue(0.25);
            cell(sheet, 4).setCellValue(1.5);
        }));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aDecimalHasTheDigitsOfTheFormatOfItsCell(String extension) throws Exception {
        assertEquals(List.of("0.33", "2.50", "33%"), read(extension, (workbook, sheet) -> {
            Cell third = cell(sheet, 1);
            third.setCellValue(1.0 / 3);
            third.setCellStyle(format(workbook, "0.00"));
            Cell half = cell(sheet, 2);
            half.setCellValue(2.5);
            half.setCellStyle(format(workbook, "0.00"));
            Cell percentage = cell(sheet, 3);
            percentage.setCellValue(1.0 / 3);
            percentage.setCellStyle(format(workbook, "0%"));
        }));
    }

    /** What is read from a cell with the number of each row and its format, all in one sheet. */
    private List<String> read(String extension, Object[][] rows) throws Exception {
        return read(extension, (workbook, sheet) -> {
            for (int i = 0; i < rows.length; i++) {
                Cell cell = cell(sheet, i + 1);
                cell.setCellValue(((Number) rows[i][0]).doubleValue());
                cell.setCellStyle(format(workbook, (String) rows[i][1]));
            }
        });
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aDateWithATextInItsFormatIsADate(String extension) throws Exception {
        assertEquals(List.of("15 de March", "Wednesday, March 15, 2023", "15 de March de 2023", "12 h 05"),
                     read(extension, new Object[][]{
                             {45000.5, "d \"de\" mmmm"}, {45000.5, "dddd, mmmm d, yyyy"},
                             {45000, "[$-C0A]d \"de\" mmmm \"de\" yyyy;@"}, {45000.0 + 725.0 / 1440, "h \"h\" mm"}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aWorkbookThatCountsTheDaysFrom1904GivesItsDates(String extension) throws Exception {
        assertEquals(List.of("16/03/2027", "0.25", "-2"), read(extension, (workbook, sheet) -> {
            if (workbook instanceof XSSFWorkbook xlsx) {
                xlsx.getCTWorkbook().getWorkbookPr().setDate1904(true);
            } else {
                ((DateWindow1904Record) ((HSSFWorkbook) workbook).getInternalWorkbook()
                        .findFirstRecordBySid(DateWindow1904Record.sid)).setWindowing((short) 1);
            }
            Cell date = cell(sheet, 1);
            date.setCellValue(45000.5);
            date.setCellStyle(format(workbook, "dd/mm/yyyy"));
            cell(sheet, 2).setCellValue(0.25);
            Cell negative = cell(sheet, 3);
            negative.setCellValue(-1);
            negative.setCellStyle(format(workbook, "d;-d"));
        }));
    }

    /** Excel has formats of its own, such as 55 in Japanese, that a workbook may use without writing them. */
    @Test void aCellWhoseFormatIsNotInTheWorkbookIsReadWithoutFormat() throws Exception {
        assertEquals(List.of("45000.5"), read("xlsx", (workbook, sheet) -> {
            CellStyle style = workbook.createCellStyle();
            style.setDataFormat((short) 55);
            Cell cell = cell(sheet, 1);
            cell.setCellValue(45000.5);
            cell.setCellStyle(style);
        }));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void whatACellShowsDoesNotDependOnTheOnesReadBefore(String extension) throws Exception {
        assertEquals(List.of("-1", "00:00.0", "-1", "1899-12-31"), read(extension, new Object[][]{
                {-1, "mm:ss.0"}, {0.5, "mm:ss.0"}, {-1, "yyyy-mm-dd"}, {0.5, "yyyy-mm-dd"}}));
        assertEquals(List.of("00:00.0", "-1", "1899-12-31", "-1"), read(extension, new Object[][]{
                {0.5, "mm:ss.0"}, {-1, "mm:ss.0"}, {0.5, "yyyy-mm-dd"}, {-1, "yyyy-mm-dd"}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aFormatWithSectionsIsThatOfTheSignOfTheNumber(String extension) throws Exception {
        String accounting = "_(* #,##0.00_);_(* \\(#,##0.00\\);_(* \"-\"??_);_(@_)";
        assertEquals(List.of("1.05E+0", "1.05E+0", "15 de March", "(5)", "(5)", "12:00", "none", "(2.50)",
                             "1,234.50", "(1,234.50)", "-"),
                     read(extension, new Object[][]{
                             {1.05, "0.##E+0"}, {1.05, "0.##E+0;-0.##E+0;0"}, {45000, "d \"de\" mmmm;-0;0"},
                             {-5, "0;(0);0;@"}, {-5, "0;(0);0;@;x"}, {0.5, "[h]:mm;0;0"}, {0, "0;-0;\"none\""},
                             {-2.5, "0.00;(0.00)"}, {1234.5, accounting}, {-1234.5, accounting}, {0, accounting}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aNegativeNumberWhoseSectionIsADateIsRead(String extension) throws Exception {
        assertEquals(List.of("-1", "-12:00", "-15/03/2023"), read(extension, new Object[][]{
                {-1, "d;-d"}, {-0.5, "[h]:mm;-[h]:mm"}, {-45000, "dd/mm/yyyy;-dd/mm/yyyy"}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void theTextsOfTheFormatOfANumberAreReadAsTheyAre(String extension) throws Exception {
        assertEquals(List.of("3 %", "No. 1", "5 min.", "kr.1", "3 0", "1,234.50 kr.", "-2.25 kr.", "3 a.m."),
                     read(extension, new Object[][]{
                             {3, "0\" %\""}, {1, "\"No. \"0"}, {5, "0\" min.\""}, {1, "[$kr.-406]0"}, {3, "0\" 0\""},
                             {1234.5, "#,##0.00\\ \"kr.\""}, {-2.25, "#,##0.00\\ \"kr.\";\\-#,##0.00\\ \"kr.\""},
                             {3, "0\" a.m.\""}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aSeparatorAmongTheDigitsIsKeptAndATextIsNotUsed(String extension) throws Exception {
        assertEquals(List.of("012-34-5678", "3"), read(extension, new Object[][]{
                {12345678, "000\\-00\\-0000"}, {3, "0\" h \"00"}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aNumberWithChineseOrJapaneseDigitsIsReadWithTheUsualOnes(String extension) throws Exception {
        assertEquals(List.of("1234", "5", "1235", "1234.00", "1,234.50"), read(extension, new Object[][]{
                {1234, "[DBNum1]General"}, {5, "[DBNum1][$-411]General"}, {1235, "[DBNum1]0"},
                {1234, "[DBNum1][$-804]0.00"}, {1234.5, "[DBNum3]#,##0.00"}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void generalInAFormatIsTheNumberWithoutFormat(String extension) throws Exception {
        assertEquals(List.of("3 units", "x 4", "5", "6", "-2.25", "-x 7", "General 8"), read(extension, new Object[][]{
                {3, "General\" units\""}, {4, "\"x \"General"}, {5, "General_)"}, {6, "[Red]General"},
                {-2.25, "General;-General"}, {-7, "\"x \"General"}, {8, "\"General \"0"}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aFormatThatCannotBeAppliedIsNotUsed(String extension) throws Exception {
        assertEquals(List.of("1", "2", "45000", "0.5"), read(extension, new Object[][]{
                {1, "[$$$-409]0"}, {2, "[$\\-409]0"}, {45000, "[DBNum1]yyyy"}, {0.5, "# ?/99999999999"}}));
    }

    @ParameterizedTest @ValueSource(strings = {"xlsx", "xls"})
    void aFormatWithConditionsIsNotUsed(String extension) throws Exception {
        assertEquals(List.of("1500", "2.5"), read(extension, new Object[][]{
                {1500, "[>1000]0.0,\"K\";0"}, {2.5, "[<1]0.00;[>=1]0.0"}}));
    }
}
