/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.operation;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Helpers that write numbers and arrays as text and adapt file paths to the operating system.
 *
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
public class Util {
    
    /**
	 * Returns a {@code String} with a integer with commas.<p>
	 * Example: {@code printInteger(1510000)} returns 1,510,000
	 *
	 * @param number {@code long}
	 * @return The string with commas
	 */
	public static String printInteger(long number) {
		String numberString = "";
		Deque<String> stack = new ArrayDeque<>();
		long remainder;
		do {
			remainder = number % 1000;
			number = number / 1000;
			String stackElement = "";
			if (number > 0) {
				if (remainder < 100) {
					stackElement = "0";
					if (remainder < 10) {
						stackElement = stackElement + "0";
					}
				}
				stackElement = "," + stackElement + remainder;
			} else {
				stackElement = remainder + "";
			}
			stack.push(stackElement);
		} while (number > 0);

		while (!stack.isEmpty()) {
			numberString = numberString + stack.pop();
		}
		return numberString;
	}

	/**
	 * @param arrayInts {@code int[]}
	 * @return String with ''[num 1, num 2, ... num n]''
	 */
	public static String printArrayOfIntegers(int[] arrayInts) {
		String arrayStr = "[" + arrayInts[0];
		for (int i = 1; i < arrayInts.length; i++) {
			arrayStr = arrayStr + ", " + arrayInts[i];
		}
		arrayStr = arrayStr + "]";
		return arrayStr;
	}
    
    /**
	 * Replaces every backslash in {@code windowsString} with the file separator of the running
	 * system, so the path does not change on Windows.
	 */
	public static String platformDependentPath(String windowsString) {
		return windowsString.replace("\\", File.separator);
	}

	/**
	 * Replaces every backslash in {@code path} with the file separator of the running system, as
	 * {@link #platformDependentPath(String)} does.
	 */
	public static String getOSPath(String path) {
		return platformDependentPath(path);
	}

	/**
	 * Returns the value rounded to the precision
	 *
	 * @param value           the value to be rounded
	 * @param precisionString a {@code String} like "10", "1", "0.1",
	 *                        "0.001"
	 * @return the rounded value
	 */
	public static double round(double value, String precisionString) {
        double precision = Double.parseDouble(precisionString);
		value = Math.round(value / precision) * precision;
		return value;
	}

	/**
	 * Returns a {@code String} of the value rounded to the precision and
	 * with the exact number of decimals, written after a decimal comma (3.4 with precision 0.001 is
	 * "3,400")
	 *
	 * @param value           the value to be rounded
	 * @param precisionString a {@code String} like "10", "1", "0.1",
	 *                        "0.001"
	 * @return rounded value string
	 */
	public static String roundedString(double value, String precisionString) {
		// place of decimal point in precisionString
		int precisionStringDecimalPlace = precisionString.indexOf('.');
        double precision = Double.parseDouble(precisionString);
		double roundedValue = Math.round(value / precision) * precision;
		// number of decimals in precisionString
		int numDecimals;
		if (precisionStringDecimalPlace != -1) {
			numDecimals = precisionString.length() - precisionStringDecimalPlace - 1;
		} else {
			numDecimals = -1;
		}

		String roundedString = Double.toString(roundedValue);
		if (roundedString.indexOf('.') == -1) {
			roundedString += ",0";
		} else {
			roundedString = roundedString.replace('.', ',');
		}
		// place of decimal point in roundedString
		int roundedStringDecimalPlace = roundedString.indexOf(',');

		int finalLength = roundedStringDecimalPlace + numDecimals + 1;
		if (finalLength <= roundedString.length()) {
			roundedString = roundedString.substring(0, finalLength);
		} else {
			while (finalLength > roundedString.length()) {
				roundedString += "0";
			}
		}
		return roundedString;
	}
}
