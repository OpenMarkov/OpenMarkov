/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DecimalFormat;
import java.util.HashSet;

/**
 * Static helpers to round numbers to a precision, to convert between positions in a table shown in the GUI and
 * positions in a potential, and to choose the default name of a new node.
 *
 * @author maryebra
 */
public class Util {
    
    /**
     * find the symbols for left-closed, left-open, right-closed or right-open
     * characters: whether the name of any state contains '[', '(', ')' or ']'
     *
     * @param states - array of intervals of the states
     *
     * @return true if the states has bracket symbols; false otherwise
     */
    public static boolean hasLimitBracketSymbols(State[] states) {
        
        boolean result = false;
        for (State stt : states) {
            result = (stt.getName().indexOf('[') != -1) || (
                    stt.getName().indexOf('(') != -1
            ) || (stt.getName().indexOf(')') != -1) || (stt.getName().indexOf(']') != -1);
            if (result) {
                break;
            }
        }
        return result;
    }
    
    /**
     * Gets the corresponding position on potential edited.
     *
     * @param row          row of JTable
     * @param col          column of JTable
     * @param numStates    Number of states of the node.
     * @param numOfParents Number of parents of the node.
     *
     * @return the value position on potential. -1 if the the position is
     * undetermined.
     */
    public static int toPositionOnPotentialReordered(int row, int col, int numStates, int numOfParents) {
        //ValuePosOnTable is the Relative position of the value on the table.
        //First value row position is 0. The first value row position is that
        //position next to the last parent state.
        //The firsts values of each configuration of the potential are in the last row
        int valuePosOnTable = row - numOfParents;
        if (valuePosOnTable <= -1) {
            return -1;
        }
        return numStates - (valuePosOnTable + 1) + (
                numStates * (col - 1)
        );
    }
    
    /**
     * Gets the corresponding position on JTable.
     *
     * @param index        index of the value in the potential
     * @param col          column of JTable
     * @param numOfStates  Number of states of the node.
     * @param numOfParents Number of parents of the node.
     *
     * @return the row of the JTable that shows the value.
     */
    public static int toPositionOnJtable(int index, int col, int numOfStates, int numOfParents) {
        
        return numOfParents - 1 + numOfStates + (numOfStates * (col - 1)) - index;
        
    }
    
    /**
     * Traslates a {@code String} from windows style to UNIX (change \\
     * for /)
     */
    public static String windows2unixPath(String windowsString) {
        int longStr = windowsString.length();
        String unixString = "";
        String barra = "\\";
        char barraChar = barra.charAt(0);
        for (int i = 0; i < longStr; i++) {
            char c = windowsString.charAt(i);
            if (c == barraChar) {
                unixString = unixString + "/";
            } else {
                unixString = unixString + c;
            }
        }
        return unixString;
    }
    
    /**
     * Returns a {@code String} of the value rounded to the precision and
     * with the exact number of decimals; for example, 3.4 with precision 0.001
     * is "3.400".
     *
     * @param value           the value to be rounded
     * @param precisionString a {@code String}, such as "10", "1", "0.25", or "0.001".
     *
     * @return rounded value string
     */
    
    public static String roundedString(double value, String precisionString) {
        int numDecimals;
        String pointPrecisionString;
        int indexE = precisionString.indexOf('E');
        if (indexE != -1) {
            numDecimals = Integer.parseInt(precisionString.substring(indexE + 2, indexE + 3));
            
            pointPrecisionString = "0.";
            for (int i = 0; i < numDecimals - 1; i++) {
                pointPrecisionString += "0";
            }
            pointPrecisionString += "1";
            
        } else {
            
            if (precisionString.indexOf(',') == -1 && precisionString.indexOf('.') != -1) {
                precisionString = precisionString.replace('.', ',');
            }
            // place of decimal point in precisionString
            int decimalPoint = precisionString.indexOf(',');
            int one = precisionString.indexOf('1');
            if (decimalPoint != -1 && one != -1) {
                numDecimals = one - decimalPoint;
            } else {
                numDecimals = -1;
            }
            pointPrecisionString = precisionString.replace(',', '.');
        }
        double precision = Double.parseDouble(pointPrecisionString);
        double roundedValue = Math.round(value / precision) * precision;
        // number of decimals in precisionString
        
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
        if (roundedString.indexOf('.') == -1 && roundedString.indexOf(',') != -1) {
            roundedString = roundedString.replace(',', '.');
        }
        return roundedString;
    }
    
    /** The number of decimals that a precision such as 0.01 asks for; none for 1, 2 or 10. */
    public static int numDecimalsOf(String precision) {
        return Math.max(0, new BigDecimal(precision).stripTrailingZeros().scale());
    }
    
    /**
     * Rounds {@code value} to the number of decimals of {@code precision}, as {@link #numDecimalsOf} counts them; a
     * precision of "0.25" or "0.5" rounds to a multiple of it instead. Infinite values are returned unchanged.
     *
     * @return rounded value with the given precision
     */
    public static double roundWithPrecision(double value, String precision) {
        if (value == Double.NEGATIVE_INFINITY || value == Double.POSITIVE_INFINITY) {
            return value;
        }
        String rounded;
        //double scale;
        int numDecimals;
        if (precision.equals("0.25") || precision.equals("0.5")) {
            double doublePrecision = Double.parseDouble(precision);
            double roundedValue = Math.round(value / doublePrecision) * doublePrecision;
            rounded = Double.toString(roundedValue);
            int precisionStringDecimalPlace = precision.indexOf('.');
            numDecimals = precision.length() - precisionStringDecimalPlace - 1;
        } else {
            
            numDecimals = numDecimalsOf(precision);
            
            String pattern = "#.";
            for (int i = 0; i < numDecimals; i++) {
                pattern += "#";
            }
            DecimalFormat df = new DecimalFormat(pattern);
            rounded = df.format(value);
        }
        
        int roundedStringDecimalPlace = rounded.indexOf(',');
        if (roundedStringDecimalPlace == -1 && rounded.indexOf('.') == -1) {
            rounded += ",0";
        } else if (rounded.indexOf('.') != -1) {
            rounded = rounded.replace(".", ",");
        }
        roundedStringDecimalPlace = rounded.indexOf(',');
        int finalLength = roundedStringDecimalPlace + numDecimals + 1;
        if (finalLength <= rounded.length()) {
            rounded = rounded.substring(0, finalLength);
        } else {
            while (finalLength > rounded.length()) {
                rounded += "0";
            }
        }
        rounded = rounded.replace(',', '.');
        double valueRounded = Double.parseDouble(rounded);
        
        return valueRounded;
    }
    
    public static String roundWithPrecisionToString(double value, String precision) {
        
        //double scale;
        int numDecimals;
        
        int indexE = precision.indexOf('E');
        if (indexE != -1) {
            numDecimals = Integer.parseInt(precision.substring(indexE + 2, indexE + 3));
        } else {
            int decimalPoint = precision.indexOf('.');
            int one = precision.indexOf('1');
            if (decimalPoint != -1 && one != -1) {
                numDecimals = one - decimalPoint;
            } else {
                numDecimals = 0;
            }
        }
        
        String pattern = "#.";
        for (int i = 0; i < numDecimals; i++) {
            pattern += "#";
        }
        DecimalFormat df = new DecimalFormat(pattern);
        String rounded = df.format(value);
        
        int roundedStringDecimalPlace = rounded.indexOf(',');
        if (roundedStringDecimalPlace == -1) {
            rounded += ",0";
        }
        roundedStringDecimalPlace = rounded.indexOf(',');
        int finalLength = roundedStringDecimalPlace + numDecimals + 1;
        if (finalLength <= rounded.length()) {
            rounded = rounded.substring(0, finalLength);
        } else {
            while (finalLength > rounded.length()) {
                rounded += "0";
            }
        }
        rounded = rounded.replace(',', '.');
        
        return rounded;
    }
    
    /**
     * It rounds 'x' with 'numDecimals' exact decimals, and then with one decimal
     * fewer each time, for as long as each step changes the result by less than
     * {@code epsilon}.
     *
     * @return rounded double
     */
    
    public static double roundAndReduce(double x, double epsilon, int numDecimals) {
        
        double actualRounded;
        int i;
        
        double lastRounded = roundWithPrecision(x, numDecimals);
        boolean equals = true;
        for (i = numDecimals - 1; (i >= 0) && equals; i--) {
            actualRounded = roundWithPrecision(x, i);
            equals = ((Math.abs(actualRounded - lastRounded)) < epsilon);
            if (equals) {
                lastRounded = actualRounded;
            }
        }
        return lastRounded;
    }
    
    /** Rounds {@code x} to {@code numDecimals} significant figures, not decimals. */
    public static double roundWithSignificantFigures(double x, int numDecimals) {
        return BigDecimal.valueOf(x).round(new MathContext(numDecimals)).doubleValue();
    }
    
    /**
     * It rounds 'x' with 'numDecimals' exact decimals. A value too large to
     * have decimals at that scale is returned unchanged.
     *
     * @return rounded double
     */
    
    public static double roundWithPrecision(double x, int numDecimals) {
        
        double xRounded;
        
        double scale = Math.pow(10, numDecimals);
        // From 2^52 on, a double has no decimals to round (error 156)
        if (Math.abs(x * scale) >= 0x1p52) {
            return x;
        }
        xRounded = Math.round(x * scale);
        xRounded = xRounded / scale;
        
        return xRounded;
    }
    
    /**
     * This method returns the name of a new node with a specified type. The
     * name of the nodes starts with a letter that depends on its type: - Chance
     * nodes name starts with any capital letter except 'D' and 'U', and 'E' in
     * a network that can have event nodes. - Decision nodes name starts with
     * 'D'. - Utility nodes name starts with 'U'. - Event nodes name starts with
     * 'E'. Then the name continues with an index. If there are already a node
     * that starts with a desired letter, an index is added to the letter to
     * form the new name of the node.
     *
     * @param type          type of the new node.
     * @param existingNames set that contains all the existing names of nodes.
     * @param eventsAllowed whether the network can have event nodes, whose letter is then kept for them.
     *
     * @return the name of the next node that is going to be created; {@code null} for a type other than
     * chance, decision, event and utility.
     */
    public static String getNextNodeName(NodeType type, HashSet<String> existingNames, boolean eventsAllowed) {
        
        String name = null;
        
        switch (type) {
            case CHANCE: {
                name = getNextChanceNodeName(existingNames, eventsAllowed);
                break;
            }
            case DECISION: {
                name = getNextDecisionNodeName(existingNames);
                break;
            }
            case EVENT: {
                name = getNextEventNodeName(existingNames);
                break;
            }
            case UTILITY: {
                name = getNextUtilityNodeName(existingNames);
                break;
            }
            default:
                break;
        }
        return name;
    }
    
    /**
     * This method returns the name of the next chance node. If exists the node
     * 'A', then checks if exists the node 'B'. If this node already exists 'B',
     * then checks the node 'C', and so on until 'Z'. If exists the node 'Z',
     * then checks 'A1', 'B1', etc. If exists 'Z1' then checks 'A2'. The
     * letters that this method never returns are 'D' and 'U', and also 'E' if
     * the network can have event nodes.
     *
     * @param existingNames names of the nodes that exist.
     * @param eventsAllowed whether the network can have event nodes.
     *
     * @return the name of the next chance node.
     */
    private static String getNextChanceNodeName(HashSet<String> existingNames, boolean eventsAllowed) {
        String reservedLetters = eventsAllowed ? "DEU" : "DU";
        for (int index = 0; ; index++) {
            for (char letter = 'A'; letter <= 'Z'; letter++) {
                String name = letter + ((index > 0) ? Integer.toString(index) : "");
                if (reservedLetters.indexOf(letter) < 0 && !existingNames.contains(name)) {
                    return name;
                }
            }
        }
    }
    
    /**
     * This method returns the name of the next decision node. If exists the
     * node 'D', then checks if exists the node 'D1'. If this node exists, the
     * checks the node 'D2', and so on.
     *
     * @param existingNames names of the nodes that exist.
     *
     * @return the name of the next decision node.
     */
    private static String getNextDecisionNodeName(HashSet<String> existingNames) {
        
        return getNextNodeWithLetter(existingNames, 'D');
    }
    
    /**
     * This method returns the name of the next event node. If exists the
     * node 'E', then checks if exists the node 'E1'. If this node exists, the
     * checks the node 'E2', and so on.
     *
     * @param existingNames names of the nodes that exist.
     * @return the name of the next event node.
     */
    private static String getNextEventNodeName(HashSet<String> existingNames) {
        
        return getNextNodeWithLetter(existingNames, 'E');
    }
    
    /**
     * This method returns the name of the next utility node. If exists the node
     * 'U', then checks if exists the node 'U1'. If this node exists, the checks
     * the node 'U2', and so on.
     *
     * @param existingNames names of the nodes that exist.
     *
     * @return the name of the next utility node.
     */
    private static String getNextUtilityNodeName(HashSet<String> existingNames) {
        
        return getNextNodeWithLetter(existingNames, 'U');
    }
    
    /**
     * This method returns the name of the next node whose name starts with a
     * specified letter. For example the letter is 'X'. If exists the node 'X',
     * then checks if exists the node 'X1'. If this node exists, the checks the
     * node 'X2', and so on.
     *
     * @param existingNames names of the nodes that exist.
     * @param letter        letter that the next node starts with.
     *
     * @return the name of the next node that starts with a specified letter.
     */
    private static String getNextNodeWithLetter(HashSet<String> existingNames, char letter) {
        
        String name = "";
        boolean found = false;
        
        int index = 0;
        while (!found) {
            name = letter + ((index > 0) ? Integer.toString(index) : "");
            if (!existingNames.contains(name)) {
                found = true;
            } else {
                index++;
            }
        }
        return name;
    }
    
    public static String getPath() {
        return System.getProperty("user.dir");
    }
    
    public static String getResourcesPath() {
        return getPath() + "\\src\\main\\resources";
    }
    
}
