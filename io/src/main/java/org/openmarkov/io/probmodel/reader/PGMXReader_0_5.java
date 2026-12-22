/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.reader;

import org.jdom2.Element;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.ExactFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.potential.AugmentedProbTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;
import org.openmarkov.io.probmodel.strings.XMLValues;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.util.List;

/**
 * Reader of version 0.5 of ProbModelXML, the former name of version 1.0. It writes some relations in another way:
 * each one is put in the form of version 1.0 before reading it.
 *
 * @author Manuel Arias
 */
public class PGMXReader_0_5 extends PGMXReader_1_0 {

    @Override protected Potential getPotential(Element xmlPotential, ProbNet probNet, PotentialRole potentialRole)
            throws PGMXParserException {
        List<String> formulas = formulasIn(xmlPotential);
        if (!formulas.isEmpty()) {
            putFormulasAsInVersion1(xmlPotential, formulas);
        }
        if (XMLValues.EXACT_IN_0_5.toString().equals(xmlPotential.getAttributeValue(XMLAttributes.DISTRIBUTION.toString()))) {
            putTableOfValuesAsInVersion1(xmlPotential, getReferencedVariables(xmlPotential, probNet));
        }
        if (XMLValues.TREE_WITH_EXCLUDED_EVENTS_IN_0_5.toString().equals(getStringXMLPotentialType(xmlPotential))) {
            setType(xmlPotential, PotentialUtils.getPotentialName(TreeWithExcludedEventsPotential.class));
        }
        Potential potential = super.getPotential(xmlPotential, probNet, potentialRole);
        if (potential instanceof UnivariateDistrPotential distribution) {
            // A parameter whose formula is a number has that number, whatever <Parameters> says
            for (int i = 0; i < formulas.size(); i++) {
                distribution.setParameter(i, new VariableExpression(distribution.getVariables(), formulas.get(i)));
            }
        }
        return potential;
    }

    /** @return the formulas that {@code xmlPotential} has among its uncertain values, as version 0.5 writes them */
    static List<String> formulasIn(Element xmlPotential) {
        Element uncertainValues = xmlPotential.getChild(XMLTags.UNCERTAIN_VALUES.toString());
        if (uncertainValues == null) {
            return List.of();
        }
        return uncertainValues.getChildren(XMLTags.UNCERT_PARAM.toString()).stream()
                .filter(parameter -> XMLTags.FUNCTION.toString()
                                                     .equals(parameter.getAttributeValue(XMLAttributes.TYPE.toString())))
                .map(Element::getText)
                .toList();
    }

    /** Moves the formulas to {@code <Functions>}. */
    private static void putFormulasAsInVersion1(Element xmlPotential, List<String> formulas) {
        Element functions = new Element(XMLTags.FUNCTIONS.toString());
        formulas.forEach(formula -> functions.addContent(PGMXWriter_1_0.quoted(formula)));
        xmlPotential.setContent(xmlPotential.indexOf(xmlPotential.getChild(XMLTags.UNCERTAIN_VALUES.toString())), functions);
        if (XMLValues.TABLE_RELATION.toString().equals(xmlPotential.getAttributeValue(XMLAttributes.TYPE.toString()))) {
            setType(xmlPotential, PotentialUtils.getPotentialName(AugmentedProbTablePotential.class));
        }
    }

    /** A table of values is a table for a variable with states, and an exact distribution for a numeric one. */
    private static void putTableOfValuesAsInVersion1(Element xmlPotential, List<Variable> variables) {
        if (variables.getFirst().getVariableType() == VariableType.NUMERIC) {
            xmlPotential.setAttribute(XMLAttributes.DISTRIBUTION.toString(),
                                      ProbDensFunctionManager.getUniqueInstance().info(ExactFunction.class).name());
        } else {
            xmlPotential.removeAttribute(XMLAttributes.DISTRIBUTION.toString());
            setType(xmlPotential, XMLValues.TABLE_RELATION.toString());
        }
    }

    private static void setType(Element xmlPotential, String type) {
        xmlPotential.setAttribute(XMLAttributes.TYPE.toString(), type);
    }
}
