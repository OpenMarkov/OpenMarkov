/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.database.excel;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Date1904Support;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Workbook;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes the number or the date of a cell as the sheet shows it, in English and with a point for the decimals.
 *
 * @author Manuel Arias
 */
final class CellNumber {

    private static final DataFormatter FORMATTER = new DataFormatter(Locale.ENGLISH);

    /** A text between quotes, which is written as it is. */
    private static final Pattern LITERAL = Pattern.compile("\"([^\"]*)\"");
    /** What takes the place of a literal in the format of a date, which POI admits only without letters. */
    private static final String PLACE_OF_A_LITERAL = ",:,";
    /**
     * The first group is a text between quotes and the second the symbol of a currency; what matches without a group,
     * such as a separator between quotes or a sign after a backslash, is left to POI.
     */
    private static final Pattern TEXT_OF_A_NUMBER =
            Pattern.compile("[_*\\\\].|\"[-() /]*\"|\"([^\"]*)\"|\\[\\$([^\\]\\\\$-]+)(?:-[^\\]]*)?]");
    /** A text with digits of the number on both sides, which POI cannot write. */
    private static final Pattern TEXT_AMONG_DIGITS = Pattern.compile("[0#?].*[\uE000-\uF8FF].*[0#?]");
    /** The first of the signs, without a meaning for POI, that take the place of the texts of the format of a number. */
    private static final char PLACE_OF_THE_FIRST_TEXT = '\uE000';
    /** What asks for the digits of Chinese or Japanese, which POI does not know, with its language. */
    private static final Pattern DIGITS_OF_ASIA =
            Pattern.compile("(?i)(\\[\\$-[^\\]]*])?\\[DBNum\\d](\\[\\$-[^\\]]*])?");
    /** «General», which stands for the number without format; the first group is a text between quotes. */
    private static final Pattern GENERAL = Pattern.compile("(?i)(\"[^\"]*\")|General");
    private static final Pattern CONDITION = Pattern.compile("\\[\\s*[<>=]");

    private CellNumber() {
    }

    /**
     * @return what {@code cell}, which has a number, shows with its format, or null if it shows nothing. If its format
     * is not known, has conditions, cannot be applied or is for dates and the number is not one, it is written as if
     * it had no format.
     */
    static @Nullable String shownBy(Cell cell) {
        double value = cell.getNumericCellValue();
        CellStyle style = cell.getCellStyle();
        String format = style.getDataFormatString();
        if (style.getDataFormat() == 0 || format == null || CONDITION.matcher(format).find()) {
            return withoutFormat(value);
        }
        List<String> sections = sectionsOf(format);
        if (sections.size() > 1) {
            format = sections.get(value < 0 ? 1 : value == 0 && sections.size() > 2 ? 2 : 0);
            value = Math.abs(value);
        } else {
            format = sections.getFirst();
        }
        String shown;
        try {
            shown = shown(value, style.getDataFormat(), format, cell).strip();
        } catch (IllegalArgumentException | IllegalStateException formatThatCannotBeApplied) {
            return withoutFormat(cell.getNumericCellValue());
        }
        return shown.isEmpty() ? null : shown;
    }

    /**
     * @return {@code value} without a format of its own: a whole number with all its digits, where Excel would shorten
     * the long ones to powers of ten, and any other as Excel shows it
     */
    static String withoutFormat(double value) {
        if (Double.isFinite(value) && value == Math.rint(value)) {
            return new BigDecimal(value).toBigInteger().toString();
        }
        return FORMATTER.formatRawCellContents(value, 0, "General");
    }

    private static String shown(double value, int formatIndex, String format, Cell cell) {
        String withoutLiterals = LITERAL.matcher(format).replaceAll(PLACE_OF_A_LITERAL);
        if (DateUtil.isADateFormat(formatIndex, withoutLiterals)) {
            if (!DateUtil.isValidExcelDate(value)) {
                return withoutFormat(value);
            }
            String date = FORMATTER.formatRawCellContents(value, formatIndex, withoutLiterals, countsFrom1904(cell));
            for (Matcher literal = LITERAL.matcher(format); literal.find(); ) {
                date = date.replaceFirst(PLACE_OF_A_LITERAL, Matcher.quoteReplacement(literal.group(1)));
            }
            return date;
        }
        format = DIGITS_OF_ASIA.matcher(format).replaceAll("");
        String withPlace = GENERAL.matcher(format).replaceAll(found -> found.group(1) == null
                ? String.valueOf(PLACE_OF_THE_FIRST_TEXT) : Matcher.quoteReplacement(found.group()));
        if (withPlace.indexOf(PLACE_OF_THE_FIRST_TEXT) >= 0) {
            return (value < 0 ? "-" : "") + onlyText(withPlace).replace(String.valueOf(PLACE_OF_THE_FIRST_TEXT),
                                                                         withoutFormat(Math.abs(value)));
        }
        if (!withoutLiterals.matches(".*[0#@].*")) {
            return value != 0 && withoutLiterals.contains("?") ? withoutFormat(value) : onlyText(format);
        }
        return numberWithTexts(value, formatIndex, format);
    }

    /** @return {@code value} with the texts of its format as they are, or without format if they are among the digits */
    private static String numberWithTexts(double value, int formatIndex, String format) {
        List<String> texts = new ArrayList<>();
        String withoutTexts = TEXT_OF_A_NUMBER.matcher(format).replaceAll(found -> {
            String text = found.group(1) != null ? found.group(1) : found.group(2);
            if (text == null) {
                return Matcher.quoteReplacement(found.group());
            }
            texts.add(text);
            return String.valueOf((char) (PLACE_OF_THE_FIRST_TEXT + texts.size() - 1));
        });
        if (TEXT_AMONG_DIGITS.matcher(withoutTexts).find()) {
            return withoutFormat(value);
        }
        String number = FORMATTER.formatRawCellContents(value, formatIndex, withoutTexts);
        for (int i = 0; i < texts.size(); i++) {
            number = number.replace(String.valueOf((char) (PLACE_OF_THE_FIRST_TEXT + i)), texts.get(i));
        }
        return number;
    }

    /** @return the text of a format without digits, such as that of the zeros in an accounting format */
    private static String onlyText(String format) {
        return format.replaceAll("\\[\\$([^\\]-]*)[^\\]]*]", "$1").replaceAll("\\[[^\\]]*]", "")
                     .replaceAll("[_*].", "").replaceAll("[\"\\\\?]", "");
    }

    /** @return whether the workbook of {@code cell} counts the days from 1904 */
    private static boolean countsFrom1904(Cell cell) {
        Workbook workbook = cell.getSheet().getWorkbook();
        return workbook instanceof Date1904Support dates ? dates.isDate1904()
                : workbook instanceof HSSFWorkbook old && old.getInternalWorkbook().isUsing1904DateWindowing();
    }

    /** @return the sections of a format, for positive numbers, negative numbers and zeros; that of the texts is left out */
    private static List<String> sectionsOf(String format) {
        List<String> sections = new ArrayList<>();
        StringBuilder section = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < format.length(); i++) {
            char sign = format.charAt(i);
            quoted ^= sign == '"';
            if (sign == ';' && !quoted) {
                sections.add(section.toString());
                section.setLength(0);
                continue;
            }
            section.append(sign);
            if (sign == '\\' && !quoted && i + 1 < format.length()) {
                section.append(format.charAt(++i));
            }
        }
        sections.add(section.toString());
        if (sections.size() > 1 && sections.getLast().contains("@")) {
            sections.removeLast();
        }
        return sections;
    }
}
