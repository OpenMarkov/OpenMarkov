package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/**
 * This class deals with values from a data file. The format of the file is csv
 * The header contains the name of the nodes to be supplied with data
 * Each column contains the values for a node and each row is used in one simulation.
 * The first row contains the name of the nodes whose values are given in the file.
 * If there is less rows than the number of simulations, the algorithm iterates circularly
 * and extract the correspondent values in the current simulation
 *
 *  FIXME: Currently the whole file is kept in memory for speed; it will be upgraded with the option of reading the file row by row in order to save memory
 *
 *  @author cmyago
 *  @version 2
 */

public class DataFromFile {
    private final String CSV_SEPARATOR = ",";
    /**
     * Headers
     */
    private  String[] nodeNames;
     /**
     * There can be states or numbers, therefore everything is taken as a String and cast to double
     */
    private  String[][] data;

    private Path dataFilePath;

    /**
     * Line of the file where each row of {@code data} is.
     */
    private final List<Integer> lineNumbers = new ArrayList<>();

    /**
     * Row of {@code data} used in the current simulation; -1 before the first one.
     */
    private int dataIndex = -1;


    /**
     * Reads the rows of the file {@code dataFilePath}; if it is null, there is no data. Blank lines are skipped.
     *
     * @param dataFilePath <code>File</code> where simulation data is stored, or null
     * @throws UnrecoverableException if the file cannot be read or a value is missing; its cause says it to the user
     */
    DataFromFile(Path dataFilePath) {
        if (dataFilePath==null) return;
        this.dataFilePath = dataFilePath;
        List<String> lines = linesOf(dataFilePath);

        //Header with the name of the nodes
        nodeNames = lines.isEmpty() ? new String[0] : lines.getFirst().split(CSV_SEPARATOR);

        //Data
        List<String[]> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] values = lines.get(i).split(CSV_SEPARATOR, -1);
            for (int j = 0; j < nodeNames.length; j++) {
                if (j >= values.length || values[j].isBlank()) {
                    throw wrongFile(dataFilePath, "has no value for «" + nodeNames[j] + "» in line " + (i + 1) + ".");
                }
            }
            rows.add(values);
            lineNumbers.add(i + 1);
        }
        if (rows.isEmpty()) {
            throw wrongFile(dataFilePath, "has no data: it must have a line with the names of the nodes and,"
                    + " below, at least one line with their values.");
        }
        data = rows.toArray(String[][]::new);
    }

    @SuppressWarnings("ThrowInsideCatchBlockWhichIgnoresCaughtException")
    private static List<String> linesOf(Path dataFilePath) {
        try {
            return Files.readAllLines(dataFilePath);
        } catch (NoSuchFileException e) {
            throw wrongFile(dataFilePath, "does not exist.");
        } catch (CharacterCodingException e) {
            throw wrongFile(dataFilePath, "is not a text file in the encoding UTF-8.");
        } catch (IOException e) {
            throw wrongFile(dataFilePath, "cannot be read: " + e.getMessage());
        }
    }

    private static UnrecoverableException wrongFile(Path dataFilePath, String whatHappens) {
        return new UnrecoverableException(new InvalidArgumentException(
                "The file of data for the simulation, " + dataFilePath + ", " + whatHappens));
    }

    /**
     * Checks the values that the file gives to {@code variable}, if there are any.
     *
     * @throws UnrecoverableException if one is not a state of the variable or, when the variable has no states, a finite
     *                                number; its cause says it to the user
     */
    void checkValuesOf(Variable variable) {
        int column = data == null ? -1 : Arrays.asList(nodeNames).lastIndexOf(variable.getName());
        if (column == -1) {
            return;
        }
        boolean hasStates = variable.getVariableType() == VariableType.FINITE_STATES;
        for (int row = 0; row < data.length; row++) {
            String value = data[row][column];
            if (!(hasStates ? variable.containsState(value) : isFiniteNumber(value))) {
                throw wrongFile(dataFilePath, "has «" + value + "» in line " + lineNumbers.get(row) + ", which is not "
                        + (hasStates ? "a state of «" : "a number, for «") + variable.getName() + "».");
            }
        }
    }

    private static boolean isFiniteNumber(String value) {
        try {
            return Double.isFinite(Double.parseDouble(value));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Reset the treatment of the data. Next index will correspond to the first data row
     */
    public void resetData(){
        dataIndex =-1;
    }

    /**
     * Returns the index of the next data row to be processed
     * @return the row after the last one used, the first one (0) after the last row, or -1 if there is no data
     */
    public int nextDataIndex(){
        if (data == null) return -1;
        if ((data.length - 1) == dataIndex) {
            dataIndex = 0;
        } else {
            dataIndex++;
        }
        return dataIndex;
    }

    /**
     * Returns the values of row {@code dataIndex}, by node name, or null if there is no data.
     *
     * @param dataIndex index which the row of data to be used in the simulation
     */
    public HashMap<String, String> getInputValues(int dataIndex) {
        if (data ==null) return null;
        HashMap<String, String> simulationData =new HashMap<>();
        for (int i = 0; i < nodeNames.length ; i++) {
            simulationData.put(nodeNames[i],data[dataIndex][i]);
        }
        return (simulationData);
    }


}
