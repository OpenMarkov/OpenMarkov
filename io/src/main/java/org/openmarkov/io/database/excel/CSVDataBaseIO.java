/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.database.excel;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.EmptyDatabaseException;
import org.openmarkov.core.exception.ParsingSourceException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.io.database.ByteOrderMark;
import org.openmarkov.core.io.database.CaseDatabaseReader;
import org.openmarkov.core.io.database.DatabaseText;
import org.openmarkov.core.io.database.CaseDatabaseWriter;
import org.openmarkov.core.io.database.plugin.CaseDatabaseFormat;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Reader and writer of case databases in CSV files (comma-separated values): the first line of the file has the names
 * of the variables, and each of the other lines is a case. The reader also takes the semicolon as separator.
 *
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
@CaseDatabaseFormat(extension = "csv", name = "CSV") public class CSVDataBaseIO
        implements CaseDatabaseReader, CaseDatabaseWriter {
    
    /**
     * If the value of this variable is 0 all the Strings are kept as reading,
     * if the value is 1, all the Strings are changed to lower case and if the
     * value is 2, all the Strings are changed to upper case.<p>
     * This variable is useful to avoid transcription problems when the data
     * source has been entered by persons.
     */
    private static final int translateToLowerUpperCase = 0;
    
    /**
     * Builds a Bayesian network containing only variables (no links) from the given names and states.
     *
     * @param fileName             the file name, kept as the additional property {@code Name} of the network
     * @param variablesNames       the names of the variables
     * @param variablesStatesNames the state names for each variable
     *
     * @return a {@link ProbNet} containing the variables
     */
    public static ProbNet getBayesNetVariables(String fileName, List<String> variablesNames,
                                               List<List<String>> variablesStatesNames) {
        ProbNet probNet = new ProbNet(BayesianNetworkType.getUniqueInstance());
        LinkedHashMap<String, String> ioNet = new LinkedHashMap<>();
        ioNet.put("Name", fileName);
        for (int i = 0; i < variablesNames.size(); ++i) {
            String variableName = variablesNames.get(i);
            List<String> variableStateNames = variablesStatesNames.get(i);
            LinkedHashMap<String, String> infoNode = new LinkedHashMap<String, String>();
            State[] states = new State[variableStateNames.size()];
            
            for (int j = 0; j < variableStateNames.size(); ++j) {
                states[j] = new State(variableStateNames.get(j));
            }
            infoNode.put("Title", variableName);
            infoNode.put("CoordinateX", "0");
            infoNode.put("CoordinateY", "0");
            infoNode.put("UseDefaultStates", "false");
            Variable variable = new Variable(variableName, states);
            Node node = probNet.addNode(variable, NodeType.CHANCE);
            node.setAdditionalProperties(infoNode);
            infoNode.put("Name", variableName);
        }
        probNet.setAdditionalProperties(ioNet);
        
        return probNet;
    }
    
    /**
     * Opens a database from a '.csv' file and creates a ProbNet
     * building the variables and states dinamically while reading, and
     * returning the cases on the database. A file that starts with a byte order mark is refused: the mark would be
     * read as part of the name of the first column. A blank line is skipped, and a line with more or fewer values
     * than columns is refused, saying which one (error 124 of the pending list). A value that is empty or only blanks
     * is the unknown value {@code ?}, and the states of each variable are sorted alphabetically.
     *
     * @return {@code CaseDatabase} with the cases in the database.
     */
    @Override public @NotNull CaseDatabase load(File file)
            throws EmptyDatabaseException, IOException, ParsingSourceException.RepeatedVariableNames,
            ParsingSourceException.StartsWithAByteOrderMark, ParsingSourceException.WrongNumberOfValues,
            ParsingSourceException.TwoSeparators {
        ByteOrderMark.refuse(file);
        // TODO Solve: This method assumes that 1) ALL the states of every variable are always included in the dataset, 2) All the variables are discrete.
        // First row contains all the attributes names and the attributes number
        Scanner scanner = new Scanner(DatabaseText.read(file.toPath()));
        // first use a Scanner to get each line
        if (!scanner.hasNextLine()) {
            scanner.close();
            throw new EmptyDatabaseException(file.getName());
        }
        String firstLine = scanner.nextLine();
        char separator;
        try {
            separator = separatorOf(firstLine, file.getName());
        } catch (ParsingSourceException.TwoSeparators twoSeparators) {
            scanner.close();
            throw twoSeparators;
        }
        List<String> variablesNames = fields(firstLine, separator);
        int numColumns = variablesNames.size();
        List<List<String>> variablesStatesNames = new ArrayList<>(numColumns);
        for (int i = 0; i < numColumns; i++) {
            variablesStatesNames.add(new ArrayList<String>());
        }
        List<int[]> data = new ArrayList<int[]>(); // Read data
        List<Map<String, Integer>> variablesStates = new ArrayList<Map<String, Integer>>(); // Variables states
        for (int i = 0; i < numColumns; i++) {
            variablesStates.add(new HashMap<String, Integer>());
        }
        int numRows = 0;
        int lineNumber = 1;
        try {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                lineNumber++;
                // A blank line, such as the last one of many files, is not a case
                if (line.isBlank()) {
                    continue;
                }
                List<String> values = fields(line, separator);
                if (values.size() != numColumns) {
                    throw new ParsingSourceException.WrongNumberOfValues(file.getName(), lineNumber, values.size(),
                                                                         numColumns);
                }
                data.add(getDataLine(values, separator == ';', variablesStates, variablesStatesNames));
                numRows++;
            }
        } finally {
            scanner.close(); // ensure the underlying stream is always closed
        }
        // Sort states alphabetically and remap case indices
        List<int[]> remappings = new ArrayList<>(numColumns);
        for (int i = 0; i < numColumns; i++) {
            List<String> stateNames = variablesStatesNames.get(i);
            List<String> sortedNames = new ArrayList<>(stateNames);
            Collections.sort(sortedNames);
            Map<String, Integer> sortedIndex = new HashMap<>();
            for (int newIdx = 0; newIdx < sortedNames.size(); newIdx++) {
                sortedIndex.put(sortedNames.get(newIdx), newIdx);
            }
            int[] remap = new int[stateNames.size()];
            for (int oldIdx = 0; oldIdx < stateNames.size(); oldIdx++) {
                remap[oldIdx] = sortedIndex.get(stateNames.get(oldIdx));
            }
            remappings.add(remap);
            stateNames.clear();
            stateNames.addAll(sortedNames);
        }
        for (int[] row : data) {
            for (int j = 0; j < numColumns; j++) {
                row[j] = remappings.get(j)[row[j]];
            }
        }
        /*
         * Creation of the probNet. The probNet only contains variables but no
         * links.
         */
        ProbNet probNet = getBayesNetVariables(file.getName(), variablesNames, variablesStatesNames);
        int[][] cases = new int[numRows][numColumns];
        for (int i = 0; i < numRows; i++) {
            int[] row = data.get(i);
            for (int j = 0; j < numColumns; j++) {
                cases[i][j] = row[j];
            }
        }
        return CaseDatabaseReader.accepted(file, new CaseDatabase(probNet.getVariables(), cases));
    }
    
    /**
     * Writes the database in UTF-8, with commas between the values and a line for the names of the variables and for
     * each case; a value with a comma, a semicolon, a quote or a line break goes between double quotes.
     */
    @Override public void save(File file, CaseDatabase database) throws IOException {
        try (Writer writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            // Resource to write text file
//			FileOutputStream fileOut = new FileOutputStream(fileName);
//			writer = new OutputStreamWriter(fileOut);
            // Write the first line with the variables names
            List<Variable> variables = database.getVariables();
            int numVariablesMinus1 = variables.size() - 1;
            for (int i = 0; i < numVariablesMinus1; i++) {
                writer.write(written(variables.get(i).getName()) + ",");
            }
            writer.write(written(variables.get(numVariablesMinus1).getName()) + "\r\n");
            for (int row = 0; row < database.getCases().length; row++) {
                for (int column = 0; column < numVariablesMinus1; column++) {
                    Variable variable = variables.get(column);
                    writer.write(written(variable.getStateName(database.getCases()[row][column])) + ",");
                }
                Variable variable = variables.get(numVariablesMinus1);
                writer.write(written(variable.getStateName(database.getCases()[row][numVariablesMinus1])) + "\r\n");
            }
        }
    }
    
    /**
     * This method writes a CSV database file
     *
     * @param file    {@code File} path to the resulting .csv file
     * @param probNet {@code ProbNet} contains the list of variables
     * @param cases   {@code ArrayList} of {@code int[]} examples to
     *                save in the database
     */
    public void save(File file, ProbNet probNet, ArrayList<int[]> cases) throws IOException {
        int numCases = cases.size();
        int[][] newCases = new int[numCases][];
        for (int i = 0; i < newCases.length; i++) {
            newCases[i] = cases.get(i);
        }
        save(file, new CaseDatabase(probNet.getVariables(), newCases));
    }
    
    /** @return {@code value} as it goes in a file: between double quotes, with its own doubled, if it has a separator or a quote */
    private static String written(String value) {
        boolean needsQuotes = value.contains(",") || value.contains(";") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
    
    /**
     * @return the character that separates the names of {@code firstLine}: the semicolon if it has one outside
     * quotes, and the comma otherwise
     *
     * @throws ParsingSourceException.TwoSeparators if it has both outside quotes
     */
    private static char separatorOf(String firstLine, String source) throws ParsingSourceException.TwoSeparators {
        boolean comma = fields(firstLine, ',').size() > 1;
        boolean semicolon = fields(firstLine, ';').size() > 1;
        if (comma && semicolon) {
            throw new ParsingSourceException.TwoSeparators(source);
        }
        return semicolon ? ';' : ',';
    }
    
    /**
     * @return the values of {@code line}, in order, empty ones included. A value that starts with a double quote
     * goes up to its closing quote: it may have separators, and each quote of its own is written twice.
     */
    static List<String> fields(String line, char separator) {
        List<String> fields = new ArrayList<>();
        int position = 0;
        while (true) {
            StringBuilder field = new StringBuilder();
            if (position < line.length() && line.charAt(position) == '"') {
                position++;
                while (position < line.length()) {
                    char character = line.charAt(position++);
                    if (character != '"') {
                        field.append(character);
                    } else if (position < line.length() && line.charAt(position) == '"') {
                        field.append('"');
                        position++;
                    } else {
                        break;
                    }
                }
            }
            while (position < line.length() && line.charAt(position) != separator) {
                field.append(line.charAt(position++));
            }
            fields.add(field.toString());
            if (position >= line.length()) {
                return fields;
            }
            position++;
        }
    }
    
    /**
     * Reads a data line of a 'csv' file.
     *
     * @param fields               the values of the line
     * @param commaIsDecimal       whether a number written with a comma, as 70,5, is read as 70.5
     * @param variablesStates      Current states of variables that can be updated
     * @param variablesStatesNames per-variable ordered list of state names, updated as new states are found
     *
     * @return A data line, each cell contains the state number readed.
     */
    private static int[] getDataLine(List<String> fields, boolean commaIsDecimal,
                                     List<Map<String, Integer>> variablesStates,
                                     List<List<String>> variablesStatesNames) {
        int[] statesLines = new int[variablesStates.size()];
        for (int numVariable = 0; numVariable < fields.size(); numVariable++) {
            String stateVariable = fields.get(numVariable);
            if (commaIsDecimal && stateVariable.strip().matches("[+-]?\\d+,\\d+")) {
                stateVariable = stateVariable.strip().replace(',', '.');
            }
            switch (translateToLowerUpperCase) {
                case 1:
                    stateVariable = stateVariable.toLowerCase();
                    break;
                case 2:
                    stateVariable = stateVariable.toUpperCase();
                    break;
                default:
                    break;
            }
            // An empty field is an unknown value, as a blank cell of an Excel sheet
            if (stateVariable.isBlank()) {
                stateVariable = "?";
            }
            Map<String, Integer> variableStates = variablesStates.get(numVariable);
            Integer stateNumber = variableStates.get(stateVariable);
            if (stateNumber == null) {
                stateNumber = variableStates.size();
                variableStates.put(stateVariable, stateNumber);
                variablesStatesNames.get(numVariable).add(stateVariable);
            }
            statesLines[numVariable] = stateNumber;
        }
        return statesLines;
    }
    
}
