/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.heuristic.fileElimination;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Elimination heuristic that eliminates the variables in the order in which a file names them, one per line.
 *
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
public class FileElimination extends EliminationHeuristic {

	/** The position Hugin writes before the name, as in {@code "   24 Row0"}. */
	private static final Pattern POSITION_AND_NAME = Pattern.compile("\\s*\\d+\\s+(.*?)\\s*");

	// Attributes
	/** The variables named in the file, in a single group, the first one named last. */
	protected final List<List<Variable>> fileVariables;

	// Constructor

	/**
     * Reads the order with {@link #readEliminationOrder(String, List)}.
     *
     * @param setsOfVariablesToEliminate the variables that the file may name
     * @param fileName                   path of the network file; the order is read from the file with the same
     *                                   path and the extension {@code hugin}
	 */
	public FileElimination(ProbNet probNet, List<List<Variable>> setsOfVariablesToEliminate, String fileName) {
		super(probNet, setsOfVariablesToEliminate);
        fileVariables = readEliminationOrder(fileName, setsOfVariablesToEliminate);
	}

	/**
	 * Reads the elimination order from the file with the path of {@code fileName} and the extension {@code hugin}.
	 * Each line that is not blank names a variable of {@code setsOfSetsVariables}, after its position or alone.
	 *
     * @return a list with a single group: the variables named in the file, in reverse order
     * @throws UncheckedIOException if the file cannot be read
     * @throws InvalidArgumentException if a line names no variable of {@code setsOfSetsVariables}
	 */
	public static List<List<Variable>> readEliminationOrder(String fileName, List<List<Variable>> setsOfSetsVariables) {

		String orderFileName = replaceExtension(fileName, "hugin");

		List<String> lines;
		try {
			lines = Files.readAllLines(Path.of(orderFileName));
		} catch (IOException ioException) {
			throw new UncheckedIOException("Cannot read the elimination order from " + orderFileName, ioException);
		}

		Map<String, Variable> variablesByName = new HashMap<>();
		for (List<Variable> variables : setsOfSetsVariables) {
			for (Variable variable : variables) {
				variablesByName.putIfAbsent(variable.getName(), variable);
			}
		}

		List<Variable> allVariables = new ArrayList<>();
		for (String line : lines) {
			if (line.isBlank()) {
				continue;
			}
			String name = variableNameIn(line);
			Variable variable = variablesByName.get(name);
			if (variable == null) {
				throw new InvalidArgumentException(line, "fileName",
						"line of " + orderFileName + " names no variable of the network: " + name);
			}
			allVariables.add(variable);
		}

		// Reverse variables because they will be taken from the last to the first in the array.
		Collections.reverse(allVariables);

		List<List<Variable>> orderedVariables = new ArrayList<>(1);
		orderedVariables.add(allVariables);
		return orderedVariables;
	}

	/**
	 * Returns the name of the variable a line names. A line of the file is the position and then the name,
	 * as Hugin writes it — {@code "   24 Row0"} — so the position is dropped; a line that is only a
	 * name is taken whole.
	 */
	private static String variableNameIn(String line) {
		Matcher positionAndName = POSITION_AND_NAME.matcher(line);
		return positionAndName.matches() ? positionAndName.group(1) : line.strip();
	}

	/**
	 * Returns the same path with the extension of its file name replaced by {@code extension}, or with
	 * {@code extension} appended if the file name has none.
	 */
	private static String replaceExtension(String fileName, String extension) {
		int lastDot = fileName.lastIndexOf('.');
		int lastSeparator = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
		return lastDot > lastSeparator ? fileName.substring(0, lastDot + 1) + extension
				: fileName + "." + extension;
	}

	// Methods
	@Override
    public Variable getVariableToDelete() {
		Variable variable = null;
		List<Variable> variables = null;
		int i = fileVariables.size();
        while (--i >= 0 && (variables = fileVariables.get(i)).isEmpty()) {
        }
		if (i >= 0) {
			variable = variables.get(variables.size() - 1);
		}
		return variable;
	}
    
    /**
     * Removes from the order the variable that {@link #getVariableToDelete()} suggests, whichever variable the edit
     * refers to.
     */
    @Override public void afterEditExecutes(PNEdit edit) {
		Variable variableToEliminate = getVariableToDelete();
		fileVariables.get(0).remove(variableToEliminate);
	}

}
