/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.writer;

import org.jdom2.CDATA;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.IllegalDataException;
import org.jdom2.filter.Filters;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.Properties;
import org.openmarkov.core.model.network.constraint.ConstraintManager;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.OnlyContinuousVariables;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionType;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeUtils;
import org.openmarkov.io.probmodel.reader.PGMXReader_0_2;
import org.openmarkov.io.probmodel.strings.Version;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;
import org.openmarkov.io.probmodel.strings.XMLValues;
import org.openmarkov.io.probmodel.strings.XMLWords;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Writer of a network and its evidence in version 0.2 of ProbModelXML, the format of the {@code .pgmx} files.
 * {@link PGMXWriter_1_0} extends it to version 1.0.
 *
 * @author Manuel Arias
 * @version 1.0
 */
@FormatType(name = "PGMXWriter0_2", extensions = {"pgmx", "xml"}, description = "OpenMarkov.0.2")
public class PGMXWriter_0_2 implements ProbNetWriter {
    
    // Attributes
    /**
     * The version format
     */
    protected String formatVersion;
    
    public PGMXWriter_0_2() {
        formatVersion = Version.V02.written();
    }
    
    // Methods
    
    /**
     * Writes the network and its evidence to the file {@code netName}. The findings of variables that are not in the
     * network are removed from {@code evidences}. Nothing is written if the network has a relation that the reader of
     * this format could not read back.
     *
     * @param netName   the path of the file
     * @param evidences the evidence cases to save with the network; may be {@code null}
     */
    @SuppressWarnings("ThrowInsideCatchBlockWhichIgnoresCaughtException")
    @Override
    public void write(String netName, ProbNet probNet, List<EvidenceCase> evidences) throws WriterException.TryingToWriteANullProbNet, WriterException.TryingToWriteAProbNetWithoutName, WriterException.CannotCreateFile, WriterException.NetworkTypeNotSupportedByFormat, WriterException.RelationNotSupportedByFormat, WriterException.PotentialWithoutRole, WriterException.CharacterAFileCannotKeep {
        if (probNet == null) {
            throw new WriterException.TryingToWriteANullProbNet();
        }
        if (netName == null) {
            throw new WriterException.TryingToWriteAProbNetWithoutName(probNet);
        }
        if (probNet.getNetworkType() instanceof DESNetworkType && !this.savesNetworksOfEvents()) {
            throw new WriterException.NetworkTypeNotSupportedByFormat(probNet.getNetworkType(), formatVersion);
        }
        if (this.writesPotentialRoles()) {
            for (Potential potential : probNet.getPotentials()) {
                if (potential.getPotentialRole() == null) {
                    String nodeName = potential.getNumVariables() == 0 ? "?" : potential.getVariable(0).getName();
                    throw new WriterException.PotentialWithoutRole(nodeName);
                }
            }
        }
        // PrintWriter out = new PrintWriter(new FileOutputStream(netName));
        Element root = new Element(XMLTags.PROB_MODEL_XML.toString());
        root.setAttribute(XMLAttributes.FORMAT_VERSION.toString(), formatVersion);
        try {
            writeXMLProbNet(probNet, root);
            writeInferenceOptions(probNet, root);
            writePolicies(probNet, root);
            writeEvidence(probNet, evidences, root);
            writeVariableType(probNet, root);
            writeDefaultStates(probNet, root);
        } catch (IllegalDataException textThatCannotBeKept) {
            throw new WriterException.CharacterAFileCannotKeep(textThatCannotBeKept.getMessage());
        }
        this.checkTheRelationsCanBeReadBack(root);
        Document document = new Document(root);
        XMLOutputter xmlOutputter = new XMLOutputter(Format.getPrettyFormat());
        
        try (FileOutputStream out = new FileOutputStream(netName)) {
            xmlOutputter.output(document, out);
            out.flush();
        } catch (IOException e) {
            throw new WriterException.CannotCreateFile(netName);
        }
    }
    
    /** Whether this format saves the networks of discrete events, with their Monte Carlo options. */
    protected boolean savesNetworksOfEvents() {
        return false;
    }
    
    /** Whether this format writes the role of each potential, which then cannot be missing. */
    protected boolean writesPotentialRoles() {
        return true;
    }
    
    /** @return the reader of this format, which has to be able to read back every relation saved */
    protected PGMXReader_0_2 readerOfThisFormat() {
        return new PGMXReader_0_2();
    }
    
    /**
     * Refuses to save a relation that the reader of this format could not read back: the file would lose it
     * and could not be opened. Nothing is saved then.
     *
     * @param root the whole file, before it is saved
     */
    private void checkTheRelationsCanBeReadBack(Element root) throws WriterException.RelationNotSupportedByFormat {
        PGMXReader_0_2 reader = this.readerOfThisFormat();
        for (Element potential : root.getDescendants(Filters.element(XMLTags.POTENTIAL.toString()))) {
            String type = potential.getAttributeValue(XMLAttributes.TYPE.toString());
            if (type != null && !reader.canReadPotentialType(type)) {
                throw new WriterException.RelationNotSupportedByFormat(nodeOf(potential), type, formatVersion);
            }
        }
    }
    
    /** @return the node whose relation contains {@code potential}: the first variable that relation names */
    private static String nodeOf(Element potential) {
        Element relation = potential;
        for (Element parent = potential.getParentElement(); parent != null; parent = parent.getParentElement()) {
            if (parent.getName().equals(XMLTags.POTENTIAL.toString())) {
                relation = parent;
            }
        }
        Element variable = relation.getChild(XMLTags.UTILITY_VARIABLE.toString());
        if (variable == null && relation.getChild(XMLTags.VARIABLES.toString()) != null) {
            variable = relation.getChild(XMLTags.VARIABLES.toString()).getChild(XMLTags.VARIABLE.toString());
        }
        if (variable == null) {
            return "?";
        }
        // The name of a variable of a time slice already ends with it, as in "Health [1]"
        return variable.getAttributeValue(XMLAttributes.NAME.toString());
    }
    
    /**
     * Removes from {@code evidence} the variables that are no longer
     * present in {@code probNet}.
     *
     * @param probNet  the probabilistic network to check variables against
     * @param evidence the list of evidence cases to clean up
     */
    protected static void removeMissingVariablesFromEvidence(ProbNet probNet, List<EvidenceCase> evidence) {
        HashSet<Variable> probNetVariables = new HashSet<Variable>(probNet.getVariables());
        for (EvidenceCase evidenceCase : evidence) {
            List<Variable> evidenceVariables = evidenceCase.getVariables();
            for (Variable variable : evidenceVariables) {
                if (!probNetVariables.contains(variable)) {
                    evidenceCase.removeFinding(variable.getName());
                }
            }
        }
    }
    
    /** Adds to {@code root} the element of the network, with its type and its contents. */
    protected void writeXMLProbNet(ProbNet probNet, Element root) {
        Element probNetElement = new Element(XMLTags.PROB_NET.toString());
        probNetElement.setAttribute(XMLAttributes.TYPE.toString(), getXMLNetworkType(probNet));
        getProbNetChildren(probNet, probNetElement);
        root.addContent(probNetElement);
    }
    
    /**
     * Adds to {@code root} the inference options of the network: its multicriteria options, if it has a type of
     * multicriteria analysis, and its temporal options, if it may have temporal variables.
     */
    protected void writeInferenceOptions(ProbNet probNet, Element root) {
        Element inferenceOptionsElement = new Element(XMLTags.INFERENCE_OPTIONS.toString());
        
        if (probNet.getInferenceOptions().getMultiCriteriaOptions().getMulticriteriaType() != null) {
            getMulticriteriaOptions(probNet, inferenceOptionsElement);
        }
        
        if (!probNet.hasConstraintOfClass(OnlyAtemporalVariables.class)) {
            getTemporalOptions(probNet, inferenceOptionsElement);
        }
        
        root.addContent(inferenceOptionsElement);
    }
    
    
    /**
     * Adds to {@code root} the evidence cases, if there are any, after removing from them the findings of variables
     * that are not in the network.
     */
    protected static void writeEvidence(ProbNet probNet, List<EvidenceCase> evidence, Element root) {
        if (evidence != null && !evidence.isEmpty()) {
            removeMissingVariablesFromEvidence(probNet, evidence);
            Element evidenceElement = new Element(XMLTags.EVIDENCE.toString());
            for (EvidenceCase evidenceCase : evidence) {
                Element evidenceCaseElement = new Element(XMLTags.EVIDENCE_CASE.toString());
                for (Finding finding : evidenceCase.getFindings()) {
                    Element findingElement = new Element(XMLTags.FINDING.toString());
                    findingElement.setAttribute(XMLAttributes.VARIABLE.toString(), finding.getVariable().getName());
                    if (finding.getVariable().getVariableType() == VariableType.FINITE_STATES) {
                        findingElement.setAttribute(XMLAttributes.STATE.toString(), finding.getState());
                    } else {
                        findingElement.setAttribute(XMLAttributes.NUMERIC_VALUE.toString(),
                                                    Double.toString(finding.getNumericalValue()));
                    }
                    evidenceCaseElement.addContent(findingElement);
                }
                evidenceElement.addContent(evidenceCaseElement);
                
            }
            root.addContent(evidenceElement);
        }
    }
    
    /**
     * Adds to {@code probNetElement} the contents of the network: its constraints, comment, criteria, agents,
     * language, time unit, properties, variables, links and potentials.
     */
    protected void getProbNetChildren(ProbNet probNet, Element probNetElement) {
        getAdditionalConstraints(probNet, probNetElement, new Element(XMLTags.ADDITIONAL_CONSTRAINTS.toString()));
        getProbNetComment(probNet, probNetElement, new Element(XMLTags.COMMENT.toString()));
        getDecisionCriteria(probNet, probNetElement, new Element(XMLTags.DECISION_CRITERIA.toString()));
        getAgents(probNet, probNetElement, new Element(XMLTags.AGENTS.toString()));
        getLanguage(probNet, probNetElement, new Element(XMLTags.LANGUAGE.toString()));
        getTemporaUnit(probNet, probNetElement);
        getAdditionalProperties(probNet, probNetElement);
        getVariables(probNet, probNetElement, new Element(XMLTags.VARIABLES.toString()));
        getLinks(probNet, probNetElement, new Element(XMLTags.LINKS.toString()));
        getPotentials(probNet, probNetElement, new Element(XMLTags.POTENTIALS.toString()));
    }
    
    /**
     * Adds to {@code probNetElement} the cycle length of a network that may have temporal variables, if it has one;
     * of a network of events, only the unit of time.
     */
    protected static void getTemporaUnit(ProbNet probNet, Element probNetElement) {
        if (!probNet.hasConstraintOfClass(OnlyAtemporalVariables.class) && probNet.getCycleLength() != null) {
            Element temporalUnitElement = new Element(XMLTags.TIME_UNIT.toString());
            CycleLength cycleLength = probNet.getCycleLength();
            if (probNet.getNetworkType() instanceof DESNetworkType) {
                temporalUnitElement.setAttribute(XMLAttributes.UNIT.toString(),
                                                 XMLWords.TIME_UNITS.of(cycleLength.getUnit()));
            } else {
                temporalUnitElement.setAttribute(XMLAttributes.UNIT.toString(),
                                                 XMLWords.CYCLE_UNITS.of(cycleLength.getUnit()));
                temporalUnitElement.setAttribute(XMLTags.VALUE.toString(), String.valueOf(cycleLength.getValue()));
            }
            probNetElement.addContent(temporalUnitElement);
        }
        
    }
    
    /**
     * Adds to {@code probNetElement} the additional properties of the network, leaving out those without a value;
     * nothing if the network has none.
     */
    protected static void getAdditionalProperties(ProbNet probNet, Element probNetElement) {
        Element propertiesElement = new Element(XMLTags.ADDITIONAL_PROPERTIES.toString());
        Set<String> additionalProperties = probNet.getAdditionalProperties().keySet();
        if (!additionalProperties.isEmpty()) {
            for (Map.Entry<String, String> entry : probNet.getAdditionalProperties().entrySet()) {
                if (entry.getValue() == null) {
                    continue;
                }
                Element propertyElement = new Element(XMLTags.PROPERTY.toString());
                propertyElement.setAttribute(XMLAttributes.NAME.toString(), entry.getKey());
                propertyElement.setAttribute(XMLAttributes.VALUE.toString(),
                                             entry.getValue());
                propertiesElement.addContent(propertyElement);
            }
            probNetElement.addContent(propertiesElement);
        }
    }
    
    /** Adds to {@code probNetElement} the agents of the network, if it has any. */
    protected void getAgents(ProbNet probNet, Element probNetElement, Element agentsElement) {
        List<StringWithProperties> agents = probNet.getAgents();
        if (agents != null && !agents.isEmpty()) {
            for (int i = 0; i < agents.size(); i++) {
                Element agentElement = new Element(XMLTags.AGENT.toString());
                getAgent(agentsElement, agentElement, agents.get(i).getString(),
                         agents.get(i).getAdditionalProperties());
                agentsElement.addContent(agentElement);
            }
            
            /*
             * for (String agentName : agents.getValuesInAString()) {
             * getAgent(agentsElement, new Element(XMLTags.AGENT.toString()),
             * agentName, agents.getProperties(agentName)); }
             */
            probNetElement.addContent(agentsElement);
        }
    }
    
    /** Sets in {@code agentElement} the name of the agent and, if it has any, its properties. */
    protected void getAgent(Element agentsElement, Element agentElement, String agentName,
                            Properties properties) {
        agentElement.setAttribute(XMLAttributes.NAME.toString(), agentName);
        if (properties != null && properties.size() > 0) {
            Element additionalPropertiesElement = getPropertiesElement(properties);
            agentElement.addContent(additionalPropertiesElement);
        }
    }
    
    /** Adds to {@code probNetElement} the decision criteria of the network, if it has any. */
    protected static void getDecisionCriteria(ProbNet probNet, Element probNetElement, Element decisionCriteriaElement) {
        List<Criterion> decisionCritera = probNet.getDecisionCriteria();
        if (decisionCritera != null && !decisionCritera.isEmpty()) {
            for (int i = 0; i < decisionCritera.size(); i++) {
                getCriterion(
                        decisionCriteriaElement,
                        new Element(XMLTags.CRITERION.toString()),
                        decisionCritera.get(i).getCriterionName(),
                        decisionCritera.get(i).getCriterionUnit());
                
            }
            probNetElement.addContent(decisionCriteriaElement);
        }
    }
    
    /** Adds to {@code decisionCriteriaElement} a criterion with its name and, if it is not null, its unit. */
    protected static void getCriterion(Element decisionCriteriaElement, Element criterionElement,
                                       String criterionName, String criterionUnit) {
        criterionElement.setAttribute(XMLAttributes.NAME.toString(), criterionName);
        if (criterionUnit != null) {
            criterionElement.setAttribute(XMLAttributes.UNIT.toString(), criterionUnit);
        }
        decisionCriteriaElement.addContent(criterionElement);
    }
    
    /** Returns a {@code Properties} element with a {@code Property} for each of {@code properties}. */
    protected Element getPropertiesElement(Properties properties) {
        Element additionalPropertiesElement = new Element(XMLTags.PROPERTIES.toString());
        for (String propertyName : properties.getKeySet()) {
            Element propertyElement = new Element(XMLTags.PROPERTY.toString());
            propertyElement.setAttribute(XMLAttributes.NAME.toString(), propertyName);
            propertyElement.setAttribute(XMLAttributes.VALUE.toString(), properties.get(propertyName).toString());
            additionalPropertiesElement.addContent(propertyElement);
        }
        return additionalPropertiesElement;
    }
    
    /**
     * Adds to {@code probNetElement} the additional constraints of the network that its network type does not apply,
     * if it has any, each one by its name in {@link ConstraintManager}. The data of a constraint, such as the maximum
     * number of parents, is not written.
     */
    protected static void getAdditionalConstraints(ProbNet probNet, Element probNetElement, Element constraintsElement) {
        NetworkType networkType = probNet.getNetworkType();
        for (PNConstraint constraint : probNet.getAdditionalConstraints()) {
            if (!networkType.isApplicableConstraint(constraint)) {
                constraintsElement.addContent(
                        new Element(XMLTags.CONSTRAINT.toString())
                                .setAttribute(XMLAttributes.NAME.toString(),
                                              ConstraintManager.getUniqueInstance().nameOf(constraint.getClass())));
            }
        }
        if (!constraintsElement.getChildren().isEmpty()) {
            probNetElement.addContent(constraintsElement);
        }
    }
    
    /**
     * Adds to {@code probNetElement} the comment of the network, if it has one, with whether to show it when the
     * network is opened.
     */
    protected static void getProbNetComment(ProbNet probNet, Element probNetElement, Element commentElement) {
        if (probNet.getComment() != null && !probNet.getComment().isEmpty()) {
            CDATA cdata = new CDATA(FileCharacters.withoutThoseThatCannotBeKept(probNet.getComment()));
            /*
             * probNetElement.addContent( commentElement.setText( probNet.
             * getComment() ) );
             */
            commentElement.setAttribute(XMLAttributes.SHOW_WHEN_OPENING_NETWORK.toString(),
                                        String.valueOf(probNet.getShowCommentWhenOpening()));
            probNetElement.addContent(commentElement.addContent(cdata));
        }
    }
    
    /** Adds to {@code probNetElement} the language kept among the additional properties of the network, if any. */
    protected static void getLanguage(ProbNet probNet, Element probNetElement, Element languageElement) {
        if (probNet.getAdditionalProperties().get(XMLTags.LANGUAGE.toString()) != null)
            probNetElement.addContent(
                    languageElement.setText(probNet.getAdditionalProperties().get(XMLTags.LANGUAGE.toString())));
    }
    
    /** Adds to {@code probNetElement} the variables of the network, if it has any nodes. */
    protected void getVariables(ProbNet probNet, Element probNetElement, Element variablesElement) {
        if (probNet.getNumNodes() > 0) {
            for (Node node : probNet.getNodes()) {
                getVariable(variablesElement, new Element(XMLTags.VARIABLE.toString()), node);
            }
            probNetElement.addContent(variablesElement);
        }
    }
    
    /** Adds to {@code variablesElement} the variable of {@code node}, with its type, its role and its contents. */
    protected void getVariable(Element variablesElement, Element variableElement, Node node) {
        writeVariableName(node.getVariable(), variableElement);
        variableElement.setAttribute(XMLAttributes.TYPE.toString(),
                                     XMLWords.VARIABLE_TYPES.of(node.getVariable().getVariableType()));
        variableElement.setAttribute(XMLAttributes.ROLE.toString(), XMLWords.NODE_TYPES.of(node.getNodeType()));
        // OOPN start
        if (node.isInput()) {
            variableElement.setAttribute(XMLAttributes.IS_INPUT.toString(), String.valueOf(node.isInput()));
        }
        // OOPN end
        getVariableChildren(variableElement, node);
        variablesElement.addContent(variableElement);
    }
    
    /**
     * Adds to {@code variableElement} the contents of the variable of {@code node}: its comment, coordinates,
     * properties, unit and precision, whether it is always observed, criterion, agent, states and thresholds, those
     * that it has.
     */
    protected void getVariableChildren(Element variableElement, Node node) {
        getCommment(variableElement, node);
        // TODO verificar que las coordenadas sean validas no null
        getCoordinates(variableElement, node);
        getAdditionalProperties(variableElement, new Element(XMLTags.ADDITIONAL_PROPERTIES.toString()), node);
        if (node.getVariable().getVariableType() != VariableType.FINITE_STATES) {
            String unit = node.getVariable().getUnit().getString();
            if (unit != null) {
                Element unitElement = new Element(XMLTags.UNIT.toString());
                unitElement.setText(String.valueOf(unit));
                variableElement.addContent(unitElement);
            }
            Element precisionElement = new Element(XMLTags.PRECISION.toString());
            double precision = node.getVariable().getPrecision();
            precisionElement = precisionElement.setText(String.valueOf(precision));
            variableElement.addContent(precisionElement);
        }
        getAlwaysObservedAttribute(variableElement, node);
        NodeType nodeType = node.getNodeType();
        if (nodeType == NodeType.UTILITY) {
            Element decisionCriterionElement = new Element(XMLTags.CRITERION.toString());
            getDecisionCriterion(variableElement, decisionCriterionElement, node);
        }
        if (node.getVariable().getAgent() != null) {
            Element agentElement = new Element(XMLTags.AGENT.toString());
            agentElement.setAttribute(XMLAttributes.NAME.toString(), node.getVariable().getAgent().getString());
            variableElement.addContent(agentElement);
        }
        VariableType variableType = node.getVariable().getVariableType();
        
        // Write states
        if (variableType == VariableType.FINITE_STATES || variableType == VariableType.DISCRETIZED) {
            getStates(variableElement, new Element(XMLTags.STATES.toString()), node);
        }
        
        // Write intervals
        if (variableType == VariableType.NUMERIC || variableType == VariableType.DISCRETIZED) {
            if (node.getNodeType() != NodeType.UTILITY) {
                getThresholds(variableElement, new Element(XMLTags.THRESHOLDS.toString()),
                              node.getVariable().getPartitionedInterval());
            }
        }
        
    }
    
    /** Adds to {@code variableElement} the thresholds of {@code partitionedInterval}, if it has any limits. */
    protected static void getThresholds(Element variableElement, Element thresholdsElement,
                                        PartitionedInterval partitionedInterval) {
        if (partitionedInterval.getLimits().length > 0) {
            int i = 0;
            for (double limit : partitionedInterval.getLimits()) {
                getThresholdElement(limit, thresholdsElement, partitionedInterval, i++);
            }
            variableElement.addContent(thresholdsElement);
        }
    }
    
    /**
     * Adds to {@code thresholdsElement} the threshold {@code limit}, the {@code i}-th of {@code partitionedInterval},
     * with the side of it that the limit belongs to.
     */
    protected static void getThresholdElement(double limit, Element thresholdsElement, PartitionedInterval partitionedInterval, int i) {
        Element thresholdElement = new Element(XMLTags.THRESHOLD.toString());
        thresholdElement.setAttribute(XMLAttributes.VALUE.toString(), String.valueOf(limit));
        thresholdElement.setAttribute(XMLAttributes.BELONGS_TO.toString(),
                                      (partitionedInterval.getBelongsToLeftSide(i) ? XMLValues.LEFT : XMLValues.RIGHT)
                                              .toString());
        thresholdsElement.addContent(thresholdElement);
    }
    
    /** Adds to {@code variableElement} the states of the variable of {@code node}. */
    protected static void getStates(Element variableElement, Element statesElement, Node node) {
        // TODO revisar el caso para variables numéricas
        for (State singleState : node.getVariable().getStates()) {
            statesElement.addContent(new Element(XMLTags.STATE.toString()).setAttribute(XMLAttributes.NAME.toString(),
                                                                                        singleState.getName()));
        }
        variableElement.addContent(statesElement);
    }
    
    /** Adds to {@code variableElement} the decision criterion of the variable of {@code node}, if it has one. */
    protected static void getDecisionCriterion(Element variableElement, Element decisionCriterion, Node node) {
        if (node.getVariable().getDecisionCriterion() != null) {
            decisionCriterion.setAttribute(XMLAttributes.NAME.toString(),
                                           node.getVariable().getDecisionCriterion().getCriterionName());
            variableElement.addContent(decisionCriterion);
        }
    }
    
    /**
     * Adds to {@code variableElement} the properties of {@code node}: its purpose, its relevance if it is not the
     * default one, and its additional properties; nothing if it has none.
     */
    protected void getAdditionalProperties(Element variableElement, Element additionalElement, Node node) {
        if (!node.getPurpose().isEmpty()) {
            Element propertyElement = new Element(XMLTags.PROPERTY.toString());
            propertyElement.setAttribute(XMLAttributes.NAME.toString(), XMLTags.PURPOSE.toString());
            propertyElement.setAttribute(XMLAttributes.VALUE.toString(), node.getPurpose());
            additionalElement.addContent(propertyElement);
        }
        if (node.getRelevance() != Node.DEFAULT_RELEVANCE) {
            Element propertyElement = new Element(XMLTags.PROPERTY.toString());
            propertyElement.setAttribute(XMLAttributes.NAME.toString(), XMLTags.RELEVANCE.toString());
            propertyElement.setAttribute(XMLAttributes.VALUE.toString(), String.valueOf(node.getRelevance()));
            additionalElement.addContent(propertyElement);
        }
        for (String propertyKey : node.getAdditionalProperties().keySet()) {
            String propertyValue = node.getAdditionalProperties().get(propertyKey);
            Element propertyElement = new Element(XMLTags.PROPERTY.toString());
            propertyElement.setAttribute(XMLAttributes.NAME.toString(), propertyKey);
            propertyElement.setAttribute(XMLAttributes.VALUE.toString(), propertyValue);
            additionalElement.addContent(propertyElement);
        }
        if (!additionalElement.getChildren().isEmpty())
            variableElement.addContent(additionalElement);
    }
    
    /** Adds to {@code variableElement} the coordinates of {@code node}, truncated to whole numbers. */
    protected static void getCoordinates(Element variableElement, Node node) {
        Element coordinatesElement = new Element(XMLTags.COORDINATES.toString());
        coordinatesElement.setAttribute(XMLAttributes.X.toString(),
                                        String.valueOf(Double.valueOf(node.getCoordinateX()).intValue()));
        coordinatesElement.setAttribute(XMLAttributes.Y.toString(),
                                        String.valueOf(Double.valueOf(node.getCoordinateY()).intValue()));
        variableElement.addContent(coordinatesElement);
    }
    
    /** Adds to {@code variableElement} the comment of {@code node}, if it has one. */
    protected static void getCommment(Element variableElement, Node node) {
        if (node.getComment() != null && !node.getComment().isEmpty()) {
            CDATA cdata = new CDATA(FileCharacters.withoutThoseThatCannotBeKept(node.getComment()));
            variableElement.addContent(new Element(XMLTags.COMMENT.toString()).setContent(cdata));
        }
    }
    
    /** Adds to {@code variableElement} an empty element that marks {@code node} as always observed, if it is. */
    protected static void getAlwaysObservedAttribute(Element variableElement, Node node) {
        if (node.isAlwaysObserved()) {
            variableElement.addContent(new Element(XMLTags.ALWAYS_OBSERVED.toString()));
        }
    }
    
    /**
     * Adds to {@code probNetElement} the links of the network, with their restrictions and revelation conditions, if
     * it has any.
     */
    protected void getLinks(ProbNet probNet, Element probNetElement, Element linksElement) {
        List<Link<Node>> links = probNet.getLinks();
        if (!links.isEmpty()) {
            for (Link<Node> link : links) {
                Element linkElement = new Element(XMLTags.LINK.toString());
                Element variableElement1 = new Element(XMLTags.VARIABLE.toString());
                Variable variable1 = link.getFrom().getVariable();
                writeVariableName(variable1, variableElement1);
                Element variableElement2 = new Element(XMLTags.VARIABLE.toString());
                Variable variable2 = link.getTo().getVariable();
                writeVariableName(variable2, variableElement2);
                linkElement.addContent(variableElement1);
                linkElement.addContent(variableElement2);
                /*
                 * linkElement.setAttribute( XMLAttributes.VAR1.toString(), ( (
                 * Node )link.getNode1().getObject() ).getName() );
                 * linkElement.setAttribute( XMLAttributes.VAR2.toString(), ( (
                 * Node)link.getNode2().getObject() ).getName() );
                 */
                linkElement.setAttribute(XMLAttributes.DIRECTED.toString(), String.valueOf(link.isDirected()));
                if (link.hasRestrictions()) {
                    getLinkRestriction(link, linkElement);
                }
                if (LinkOperations.hasRevealingConditions(link)) {
                    getRevelationConditions(link, linkElement);
                }
                // linkElement.addContent(varaibleElement)
                // TODO Write comment
                // TODO Write label
                // TODO Write additional additionalProperties
                linksElement.addContent(linkElement);
            }
            probNetElement.addContent(linksElement);
        }
    }
    
    /**
     * Writes the revelation conditions for the link: the thresholds of its intervals if the variable of its parent is
     * numeric, and its states otherwise.
     */
    protected static void getRevelationConditions(Link<Node> link, Element linkElement) {
        Node node = link.getFrom();
        VariableType varType = node.getVariable().getVariableType();
        Element revelationConditions = new Element(XMLTags.REVELATION_CONDITIONS.toString());
        if (varType == VariableType.NUMERIC) {
            List<PartitionedInterval> intervals = link.getRevealingIntervals();
            for (PartitionedInterval partitionedInterval : intervals) {
                if (partitionedInterval.getLimits().length > 0) {
                    int i = 0;
                    for (double limit : partitionedInterval.getLimits()) {
                        getThresholdElement(limit, revelationConditions, partitionedInterval, i++);
                    }
                }
            }
        } else {
            
            List<State> states = link.getRevealingStates();
            for (State state : states) {
                Element stateElement = new Element(XMLTags.STATE.toString());
                stateElement.setAttribute(XMLAttributes.NAME.toString(), state.getName());
                revelationConditions.addContent(stateElement);
            }
        }
        linkElement.addContent(revelationConditions);
    }
    
    /**
     * Writes the link restriction: adds to {@code linkElement} the restriction potential of {@code link}, if it
     * forbids some combination of states.
     */
    protected void getLinkRestriction(Link<Node> link, Element linkElement) {
        double[] table = ((TablePotential) link.getRestrictionsPotential()).getValues();
        
        boolean hasRestriction = false;
        for (int i = 0; i < table.length; i++) {
            if (table[i] == 0.0) {
                hasRestriction = true;
                break;
            }
        }
        if (hasRestriction) {
            Potential potential = link.getRestrictionsPotential();
            Element restrictionPotential = new Element(XMLTags.POTENTIAL.toString());
            String potentialType = PotentialUtils.getPotentialName(potential.getClass());
            restrictionPotential.setAttribute(XMLAttributes.TYPE.toString(), potentialType);
            restrictionPotential.setAttribute(XMLAttributes.ROLE.toString(),
                                              XMLWords.POTENTIAL_ROLES.of(PotentialRole.LINK_RESTRICTION));
            Element variables = new Element(XMLTags.VARIABLES.toString());
            Element variable1 = new Element(XMLTags.VARIABLE.toString());
            variable1.setAttribute(XMLAttributes.NAME.toString(), potential.getVariable(0).getName());
            Element variable2 = new Element(XMLTags.VARIABLE.toString());
            variable2.setAttribute(XMLAttributes.NAME.toString(), potential.getVariable(1).getName());
            variables.addContent(variable1);
            variables.addContent(variable2);
            Element valuesElement = new Element(XMLTags.VALUES.toString())
                    .setText(getValuesInAString(((TablePotential) link.getRestrictionsPotential()).getValues()));
            restrictionPotential.addContent(variables);
            restrictionPotential.addContent(valuesElement);
            linkElement.addContent(restrictionPotential);
        }
    }
    
    /** Adds to {@code probNetElement} the potentials of the network, except the policies imposed on its decisions. */
    protected void getPotentials(ProbNet probNet, Element probNetElement, Element potentialsElement) {
        List<Potential> potentials = probNet.getPotentials();
        for (Potential potential : potentials) {
            // The policies go in their own element, written by writePolicies.
            if (!isPolicy(probNet, potential)) {
                potentialsElement.addContent(getPotentialElement(probNet, potential));
            }
        }
        probNetElement.addContent(potentialsElement);
    }
    
    /**
     * @return whether the potential is the policy imposed on a decision, which is written in
     * the Policies element and not among the potentials of the network.
     */
    protected static boolean isPolicy(ProbNet probNet, Potential potential) {
        if (potential.getNumVariables() == 0) {
            return false;
        }
        return probNet.getNode(potential.getVariable(0)).getNodeType() == NodeType.DECISION
                || potential.getPotentialRole() == PotentialRole.POLICY;
    }
    
    /**
     * Writes the policies imposed on the decisions in their own element, next to the network,
     * which is where the reader looks for them.
     */
    protected void writePolicies(ProbNet probNet, Element root) {
        Element policiesElement = new Element(XMLTags.POLICIES.toString());
        for (Potential potential : probNet.getPotentials()) {
            if (isPolicy(probNet, potential)) {
                policiesElement.addContent(getPotentialElement(probNet, potential));
            }
        }
        if (!policiesElement.getChildren().isEmpty()) {
            root.addContent(policiesElement);
        }
    }
    
    /**
     * Builds the XML element of one potential. PGMX 0.2 difference with the next version:
     * potential role is written in the potential.
     */
    protected Element getPotentialElement(ProbNet probNet, Potential potential) {
        Element potentialElement = new Element(XMLTags.POTENTIAL.toString());
        getPotential(probNet, potential, potentialElement);
        setPotentialRole(potentialElement, potential);
        return potentialElement;
    }
    
    /** Writes in {@code potentialElement} the role of {@code potential}. */
    protected static void setPotentialRole(Element potentialElement, Potential potential) {
        potentialElement.setAttribute(XMLAttributes.ROLE.toString(),
                                      XMLWords.POTENTIAL_ROLES.of(potential.getPotentialRole()));
    }
    
    /** Writes in {@code potentialElement} the type, the comment, the variables and the body of {@code potential}. */
    protected void getPotential(ProbNet probNet, Potential potential, Element potentialElement) {
        // This format has no distributions: an "Exact" one with numbers is written as the exact relation
        if (potential instanceof UnivariateDistrPotential distribution && distribution.exactRelation() != null) {
            potential = distribution.exactRelation();
        }
        getPotentialAttributesAndVariables(probNet, potential, potentialElement);
        getPotentialBody(probNet, potential, potentialElement);
    }
    
    /**
     * Writes in {@code potentialElement} the type, the comment and the variables of {@code potential}; the variable of
     * a utility node goes in its own element, before the others.
     */
    protected static void getPotentialAttributesAndVariables(ProbNet probNet, Potential potential, Element potentialElement) {
        // TODO - Change in new version. compatibility with this version of pgmx  format
        // The parents of a utility node, written after its <UtilityVariable>
        List<Variable> parents = null;
        if (potential instanceof ExactDistrPotential exactDistrPotential) {
            potential = exactDistrPotential.getTablePotential();
            Variable utilityVariable = exactDistrPotential.getChildVariable(); // it could be null in Branches potentials
            getUtilityElement(potentialElement, utilityVariable);
            parents = potential.getVariables();
            
        } else if (potential instanceof SumPotential || potential instanceof ProductPotential) {
            if (potential.getPotentialRole() != PotentialRole.CONDITIONAL_PROBABILITY) {
                parents = potential.getVariables();
                getUtilityElement(potentialElement, parents.removeFirst());
            }
        }
        
        String potentialType = PotentialUtils.getPotentialName(potential.getClass());
        if (potential.getClass() == TablePotential.class) {
            potentialType = XMLValues.TABLE_RELATION.toString();
        }
        potentialElement.setAttribute(XMLAttributes.TYPE.toString(), potentialType);
        
        // TODO add function attribute
        
        getPotentialComment(potential, potentialElement);
        
        // TODO add aditionalProperties child
        
        if (parents == null) {
            getPotentialVariables(potential, potentialElement, probNet);
        } else if (!parents.isEmpty()) {
            writePotentialVariables(parents, potentialElement);
        }
    }
    
    /** Adds to {@code potentialElement} an element that names {@code utilityVariable}, if it is not null. */
    protected static void getUtilityElement(Element potentialElement, Variable utilityVariable) {
        if (utilityVariable != null) {
            Element utilityElement = new Element(XMLTags.UTILITY_VARIABLE.toString());
            writeVariableName(utilityVariable, utilityElement);
            potentialElement.addContent(utilityElement);
        }
    }
    
    /** Adds to {@code potentialElement} the comment of {@code potential}, if it has one. */
    protected static void getPotentialComment(Potential potential, Element potentialElement) {
        if (potential.getComment() != null && !potential.getComment().isEmpty()) {
            Element commentElement = new Element(XMLTags.COMMENT.toString());
            CDATA cdata = new CDATA(FileCharacters.withoutThoseThatCannotBeKept(potential.getComment()));
            potentialElement.addContent(commentElement.setContent(cdata));
        }
    }
    
    /**
     * Add the variables to the potentialElement and, whether it exists, the utility variable: when the first variable
     * of {@code potential} is the one of a utility node, it goes in its own element.
     */
    protected static void getPotentialVariables(Potential potential, Element potentialElement, ProbNet probNet) {
        // Some relations give their own list, which must not change
        List<Variable> potentialVariables = new ArrayList<>(potential.getVariables());
        if (!potentialVariables.isEmpty()
                && probNet.getNode(potentialVariables.get(0)).getNodeType() == NodeType.UTILITY) {
            Variable utilityVariable = potential.getVariable(0);
            //potential.removeVariable(utilityVariable);
            // it could be null in Branches potentials
            if (utilityVariable != null) {
                Element utilityElement = new Element(XMLTags.UTILITY_VARIABLE.toString());
                writeVariableName(utilityVariable, utilityElement);
                potentialElement.addContent(utilityElement);
            }
            potentialVariables.remove(utilityVariable);
        }
        
        if (!potentialVariables.isEmpty()) {
            writePotentialVariables(potentialVariables, potentialElement);
        }
    }
    
    /**
     * Writes in {@code potentialElement} the body of {@code potential}, which depends on its type: its table, its tree,
     * its parameters or its function. Nothing for a type that this format does not know.
     */
    protected void getPotentialBody(ProbNet probNet, Potential potential, Element potentialElement) {
        if (potential instanceof ExactDistrPotential) {
            getValuesTablePotential(((ExactDistrPotential) potential).getTablePotential(), potentialElement);
        } else if (potential instanceof TablePotential) {
            getValuesTablePotential((TablePotential) potential, potentialElement);
        } else if (potential instanceof TreeADDPotential) {
            getTreeAddPotential((TreeADDPotential) potential, potentialElement, probNet);
        } else if (potential instanceof ICIPotential) {
            getICIPotential((ICIPotential) potential, potentialElement);
        } else if (potential instanceof FunctionPotential) {
            potentialElement.addContent(getFunctionElement(((FunctionPotential) potential).getFunction()
                                                                                          .asStringExpression()));
        } else if (potential instanceof GLMPotential) { // Another type of GLMPotential, distinct from FunctionPotential
            if (potential instanceof WeibullHazardPotential) {
                if (potential instanceof ExponentialHazardPotential) {
                    getLogHazardPotential(potentialElement, (ExponentialHazardPotential) potential);
                } else {
                    getWeibullHazardPotential((WeibullHazardPotential) potential, potentialElement);
                }
            }
            getGLMPotential(potentialElement, (GLMPotential) potential);
        } else if (potential instanceof DeltaPotential) {
            getDeltaPotential(potentialElement, potential);
        } else if (potential instanceof BinomialPotential) {
            getBinomialPotential(potentialElement, potential);
        } else if (potential instanceof AugmentedProbTablePotential) {
            getAugmentedProbTablePotential(potentialElement, ((AugmentedProbTablePotential) potential).getAugmentedProbTable());
        } else if (potential instanceof ConditionalGaussianPotential gaussian) {
            getParameter(probNet, XMLTags.MEAN, gaussian.getMean(), potentialElement);
            getParameter(probNet, XMLTags.VARIANCE, gaussian.getVariance(), potentialElement);
        } else if (potential instanceof DiscretizedCauchyPotential cauchy) {
            getParameter(probNet, XMLTags.MEDIAN, cauchy.getMedian(), potentialElement);
            getParameter(probNet, XMLTags.SCALE, cauchy.getScale(), potentialElement);
        }
    }

    /** Writes {@code parameter} as a relation nested in a child of {@code potentialElement} named by {@code tag}. */
    private void getParameter(ProbNet probNet, XMLTags tag, Potential parameter, Element potentialElement) {
        Element nestedPotential = new Element(XMLTags.POTENTIAL.toString());
        getPotential(probNet, parameter, nestedPotential);
        Element parameterElement = new Element(tag.toString());
        parameterElement.addContent(nestedPotential);
        potentialElement.addContent(parameterElement);
    }
    
    
    /** Adds to {@code potentialElement} the values of the table and, if it has them, its uncertain values. */
    protected static void getValuesTablePotential(TablePotential potential, Element potentialElement) {
        Element valuesElement = new Element(XMLTags.VALUES.toString());
        valuesElement.setText(getValuesInAString(potential.getValues()));
        // Write table values to the XML file
        potentialElement.addContent(valuesElement);
        if (potential.getUncertainValues() != null) {
            Element uncertainValuesElement = getUncertainValuesElement(potential);
            potentialElement.addContent(uncertainValuesElement);
        }
    }
    
    /** Adds to {@code potentialElement} the top variable of the tree and its branches. */
    protected void getTreeAddPotential(TreeADDPotential treeADDPotential, Element potentialElement, ProbNet probNet) {
        getTreeADDQuestion(treeADDPotential, treeADDPotential.getRoot(), potentialElement, probNet);
    }
    
    /** Adds to {@code potentialElement} the variable that {@code question}, a question of {@code tree}, asks for and its branches. */
    protected void getTreeADDQuestion(TreeADDPotential tree, TreeADDQuestion question, Element potentialElement,
                                      ProbNet probNet) {
        Variable rootVariable = question.getVariable();
        Element topVarElement = new Element(XMLTags.TOP_VARIABLE.toString());
        writeVariableName(rootVariable, topVarElement); // Write the root variable at the potential's top
        potentialElement.addContent(topVarElement);
        
        Element branchesElement = new Element(XMLTags.BRANCHES.toString());
        for (TreeADDBranch branch : question.getBranches()) {
            branchesElement.addContent(getTreeADDBranch(branch, rootVariable, tree, probNet)); // Recursive branch writing
        }
        potentialElement.addContent(branchesElement);
    }
    
    /**
     * Writes in {@code potentialElement} an ICI model: the name of the model and, as subpotentials, a table of noisy
     * parameters for each parent and a table of leaky parameters.
     */
    protected static void getICIPotential(ICIPotential iciPotential, Element potentialElement) {
        potentialElement.setAttribute(XMLAttributes.TYPE.toString(), PotentialUtils.getPotentialName(ICIPotential.class));
        // Model Element
        Element modelElement = new Element(XMLTags.MODEL.toString());
        modelElement.setText(PotentialUtils.getPotentialName(iciPotential.getClass()));
        potentialElement.addContent(modelElement);
        // Subpotentials element
        Element subpotentialsElement = new Element(XMLTags.SUBPOTENTIALS.toString());
        Variable conditionedVariable = iciPotential.getVariables().get(0);
        // Noisy parameters
        for (int i = 1; i < iciPotential.getNumVariables(); ++i) {
            Variable parentVariable = iciPotential.getVariables().get(i);
            Element potentialChildElement = new Element(XMLTags.POTENTIAL.toString());
            potentialChildElement.setAttribute(XMLAttributes.TYPE.toString(), XMLValues.TABLE_RELATION.toString());
            Element variablesElement = new Element(XMLTags.VARIABLES.toString());
            Element conditionedVariableElement = new Element(XMLTags.VARIABLE.toString());
            conditionedVariableElement.setAttribute(XMLAttributes.NAME.toString(), conditionedVariable.getName());
            Element parentVariableElement = new Element(XMLTags.VARIABLE.toString());
            parentVariableElement.setAttribute(XMLAttributes.NAME.toString(), parentVariable.getName());
            variablesElement.addContent(conditionedVariableElement);
            variablesElement.addContent(parentVariableElement);
            Element parameterValuesElement = new Element(XMLTags.VALUES.toString());
            parameterValuesElement.setText(getValuesInAString(iciPotential.getNoisyParameters(parentVariable)));
            potentialChildElement.addContent(variablesElement);
            potentialChildElement.addContent(parameterValuesElement);
            subpotentialsElement.addContent(potentialChildElement);
        }
        // Leaky parameters
        Element potentialChildElement = new Element(XMLTags.POTENTIAL.toString());
        potentialChildElement.setAttribute(XMLAttributes.TYPE.toString(), XMLValues.TABLE_RELATION.toString());
        Element variablesElement = new Element(XMLTags.VARIABLES.toString());
        Element conditionedVariableElement = new Element(XMLTags.VARIABLE.toString());
        conditionedVariableElement.setAttribute(XMLAttributes.NAME.toString(), conditionedVariable.getName());
        variablesElement.addContent(conditionedVariableElement);
        Element parameterValuesElement = new Element(XMLTags.VALUES.toString());
        parameterValuesElement.setText(getValuesInAString(iciPotential.getLeakyParameters()));
        potentialChildElement.addContent(variablesElement);
        potentialChildElement.addContent(parameterValuesElement);
        subpotentialsElement.addContent(potentialChildElement);
        potentialElement.addContent(subpotentialsElement);
    }
    
    /**
     * Adds to {@code potentialElement} the time variable of the potential, if it has one, and, if its {@code isLog()}
     * is false, an element that says so.
     */
    protected static void getWeibullHazardPotential(WeibullHazardPotential weibullPotential, Element potentialElement) {
        Variable timeVariable = weibullPotential.getTimeVariable();
        if (timeVariable != null) {
            Element timeVariableElement = new Element(XMLTags.TIME_VARIABLE.toString());
            timeVariableElement.setAttribute(XMLAttributes.NAME.toString(), timeVariable.getBaseName());
            timeVariableElement.setAttribute(XMLAttributes.TIME_SLICE.toString(), timeVariable.getTimeSlice() + "");
            potentialElement.addContent(timeVariableElement);
        }
        if (!weibullPotential.isLog()) {
            Element logElement = new Element(XMLTags.LOG.toString());
            logElement.addContent("" + weibullPotential.isLog());
            potentialElement.addContent(logElement);
        }
    }
    
    /** Adds to {@code potentialElement}, if the {@code isLog()} of the potential is false, an element that says so. */
    protected static void getLogHazardPotential(Element potentialElement, ExponentialHazardPotential exponentialHazardPotential) {
        if (!exponentialHazardPotential.isLog()) {
            Element logElement = new Element(XMLTags.LOG.toString());
            logElement.addContent("" + exponentialHazardPotential.isLog());
            potentialElement.addContent(logElement);
        }
    }
    
    /**
     * Adds to {@code potentialElement} the value of a delta potential: a number if its variable is not of finite
     * states, and a state otherwise.
     */
    protected static void getDeltaPotential(Element potentialElement, Potential potential) {
        DeltaPotential deltaPotential = (DeltaPotential) potential;
        // The delta of a variable that is not of finite states keeps a number, and only that one keeps a state
        if (deltaPotential.getConditionedVariable().getVariableType() != VariableType.FINITE_STATES) {
            Element numericValueElement = new Element(XMLTags.NUMERIC_VALUE.toString());
            numericValueElement.setText(String.valueOf(deltaPotential.getNumericValue()));
            potentialElement.addContent(numericValueElement);
        } else {
            Element stateElement = new Element(XMLTags.STATE.toString());
            stateElement.setText(deltaPotential.getState().getName());
            potentialElement.addContent(stateElement);
        }
    }
    
    /** Adds to {@code potentialElement} the number of cases and the parameter theta of a binomial potential. */
    protected static void getBinomialPotential(Element potentialElement, Potential potential) {
        BinomialPotential binomialPotential = (BinomialPotential) potential;
        Element NumberOfCasesElement = new Element(XMLTags.NUMBER_OF_CASES.toString());
        NumberOfCasesElement.setText(String.valueOf(binomialPotential.getN()));
        potentialElement.addContent(NumberOfCasesElement);
        Element thetaElement = new Element(XMLTags.THETA.toString());
        thetaElement.setText(String.valueOf(binomialPotential.gettheta()));
        potentialElement.addContent(thetaElement);
    }
    
    /**
     * Adds to {@code xmlElement} the expressions of the augmented probability table, each in a {@code Param} element
     * of type {@code Function}.
     */
    protected void getAugmentedProbTablePotential(Element xmlElement, AugmentedProbTable AugmentedProbTable) {
        Element parametersElement = new Element(XMLTags.UNCERTAIN_PARAMETERS.toString());
        
        VariableExpression[] functionValues = AugmentedProbTable.getFunctionValues();
        for (VariableExpression function : functionValues) {
            Element uncertParamElement = new Element(XMLTags.PARAM.toString());
            uncertParamElement.setAttribute(XMLAttributes.TYPE.toString(), XMLTags.FUNCTION.toString());
            uncertParamElement.addContent(function.asStringExpression());
            parametersElement.addContent(uncertParamElement);
        }
        // Write table values to the XML file
        xmlElement.addContent(parametersElement);
    }
    
    
    protected static Element getCoefficientsElement(double[] coefficients) {
        Element coefficientsElement = new Element(XMLTags.COEFFICIENTS.toString());
        coefficientsElement.setText(getValuesInAString(coefficients));
        return coefficientsElement;
    }
    
    protected static Element getCovariatesElement(VariableExpression[] covariates) {
        Element covariatesElement = new Element(XMLTags.COVARIATES.toString());
        for (VariableExpression covariate : covariates) {
            Element covariateElement = new Element(XMLTags.COVARIATE.toString());
            covariateElement.setText(covariate.asStringExpression());
            covariatesElement.addContent(covariateElement);
        }
        return covariatesElement;
    }
    
    protected static Element getFunctionElement(String function) {
        Element functionElement = new Element(XMLTags.FUNCTION.toString());
        functionElement.setText(function);
        return functionElement;
    }
    
    protected static Element getCovarianceMatrixElement(double[] covarianceMatrix) {
        Element covarianceMatrixElement = new Element(XMLTags.COVARIANCE_MATRIX.toString());
        covarianceMatrixElement.setText(getValuesInAString(covarianceMatrix));
        return covarianceMatrixElement;
    }
    
    protected static Element getCholeskyDecompositionElement(double[] choleskyDecomposition) {
        Element choleskyDecompositionElement = new Element(XMLTags.CHOLESKY_DECOMPOSITION.toString());
        choleskyDecompositionElement.setText(getValuesInAString(choleskyDecomposition));
        return choleskyDecompositionElement;
    }
    
    /**
     * Adds to {@code xmlElement} the coefficients and the covariates of {@code potential}, and either its covariance
     * matrix or, if it has none, its Cholesky decomposition, if it has one.
     */
    protected static void getGLMPotential(Element xmlElement, GLMPotential potential) {
        xmlElement.addContent(getCoefficientsElement(potential.getCoefficients()));
        xmlElement.addContent(getCovariatesElement(potential.getCovariates()));
        if (potential.getCovarianceMatrix() != null) {
            xmlElement.addContent(getCovarianceMatrixElement(potential.getCovarianceMatrix()));
        } else if (potential.getCholeskyDecomposition() != null) {
            xmlElement.addContent(getCholeskyDecompositionElement(potential.getCholeskyDecomposition()));
        }
    }
    
    /**
     * Returns an element with the uncertain values of {@code potential}, which must be a {@link TablePotential} that
     * has them.
     */
    protected static Element getUncertainValuesElement(Potential potential) {
        Element uncertainValuesElement = new Element(XMLTags.UNCERTAIN_VALUES.toString());
        UncertainValue[] table = ((TablePotential) potential).getUncertainValues();
        int size = table.length;
        for (int i = 0; i < size; i++) {
            UncertainValue auxValue = table[i];
            Element auxUncertain = getUncertainValueElement(auxValue);
            uncertainValuesElement.addContent(auxUncertain);
        }
        return uncertainValuesElement;
    }
    
    /**
     * Returns a {@code Value} element with the distribution, the name and the parameters of {@code uncertainValue};
     * an empty one if it is null.
     */
    protected static Element getUncertainValueElement(UncertainValue uncertainValue) {
        Element element = new Element(XMLTags.VALUE.toString());
        if (uncertainValue != null) {
            ProbDensFunction function = uncertainValue.getProbDensFunction();
            String functionName = function.getClass().getAnnotation(ProbDensFunctionType.class).name();
            element.setAttribute(XMLAttributes.DISTRIBUTION.toString(), functionName);
            String nameParam = uncertainValue.getName();
            if (nameParam != null) {
                element.setAttribute(XMLAttributes.NAME.toString(), nameParam);
            }
            element.setText(getValuesInAString(uncertainValue.getProbDensFunction().getParameters()));
        }
        return element;
    }
    
    /** Adds to {@code targetElement} an element that names each of {@code potentialVariables}, if there are any. */
    protected static void writePotentialVariables(List<Variable> potentialVariables, Element targetElement) {
        if (!potentialVariables.isEmpty()) {
            Element variablesElement = new Element(XMLTags.VARIABLES.toString());
            for (Variable variable : potentialVariables) {
                Element variableElement = new Element(XMLTags.VARIABLE.toString());
                writeVariableName(variable, variableElement);
                variablesElement.addContent(variableElement);
            }
            // Write var names of the table potential to the XML file
            targetElement.addContent(variablesElement);
        }
    }
    
    /** Sets in {@code xmlElement} the name of {@code variable} and, if it has one, its time slice. */
    protected static void writeVariableName(Variable variable, Element xmlElement) {
        xmlElement.setAttribute(XMLAttributes.NAME.toString(), variable.getName());
        if (variable.getTimeSlice() >= 0) {
            xmlElement.setAttribute(XMLAttributes.TIME_SLICE.toString(), String.valueOf(variable.getTimeSlice()));
        }
    }
    
    /**
     * Returns the element of a branch of {@code tree}: the states or the interval of {@code topVariable} that it covers,
     * its label, and either the label of the branch it refers to or what it ends in. A subtree is written as a tree
     * with the variables of {@code tree}.
     */
    protected Element getTreeADDBranch(TreeADDBranch branch, Variable topVariable, TreeADDPotential tree,
                                       ProbNet probNet) {
        Element branchElement = new Element(XMLTags.BRANCH.toString());
        
        if (topVariable.getVariableType() == VariableType.NUMERIC) {
            Element intervalElement = new Element(XMLTags.THRESHOLDS.toString());
            // Export the left and right values of the interval. Closed/Open
            // attribute must be taken into account
            Element minThresholdElement = new Element(XMLTags.THRESHOLD.toString());
            minThresholdElement.setAttribute(XMLAttributes.VALUE.toString(),
                                             String.valueOf(branch.getLowerBound().getLimit()));
            minThresholdElement.setAttribute(XMLAttributes.BELONGS_TO.toString(),
                                             (branch.getLowerBound()
                                                    .belongsToLeft() ? XMLValues.LEFT : XMLValues.RIGHT).toString());
            intervalElement.addContent(minThresholdElement);
            Element maxThresholdElement = new Element(XMLTags.THRESHOLD.toString());
            maxThresholdElement.setAttribute(XMLAttributes.VALUE.toString(),
                                             String.valueOf(branch.getUpperBound().getLimit()));
            maxThresholdElement.setAttribute(XMLAttributes.BELONGS_TO.toString(),
                                             (branch.getUpperBound()
                                                    .belongsToLeft() ? XMLValues.LEFT : XMLValues.RIGHT).toString());
            intervalElement.addContent(maxThresholdElement);
            
            // Append the information to the element to be exported
            branchElement.addContent(intervalElement);
        } else if (topVariable.getVariableType() == VariableType.FINITE_STATES
                || topVariable.getVariableType() == VariableType.DISCRETIZED) {
            // TODO: test cardinality of variable states and InnerNode
            List<State> branchStates = branch.getBranchStates();
            
            Element states = new Element(XMLTags.STATES.toString());
            for (State state : branchStates) {
                String varStateName = state.getName();
                states.addContent(new Element(XMLTags.STATE.toString()).setAttribute(XMLAttributes.NAME.toString(),
                                                                                     varStateName));
            }
            branchElement.addContent(states);
        }
        
        // label
        if (branch.getLabel() != null) {
            Element labelElement = new Element(XMLTags.LABEL.toString());
            labelElement.setText(branch.getLabel());
            branchElement.addContent(labelElement);
        }
        if (branch.getReference() != null) {
            Element labelElement = new Element(XMLTags.REFERENCE.toString());
            labelElement.setText(branch.getReference());
            branchElement.addContent(labelElement);
            
        } else {
            Element potentialElement = new Element(XMLTags.POTENTIAL.toString());
            // In trees potential role is assumed to be the same as the tree
            // role
            // potential, so it is not necessary to indicate it
            if (branch.getSubtree() != null) {
                potentialElement.setAttribute(XMLAttributes.TYPE.toString(),
                                              PotentialUtils.getPotentialName(TreeADDPotential.class));
                getPotentialVariables(tree, potentialElement, probNet);
                getTreeADDQuestion(tree, branch.getSubtree(), potentialElement, probNet);
            } else {
                getPotential(probNet, branch.getLeaf(), potentialElement);
            }
            branchElement.addContent(potentialElement);
        }
        return branchElement;
    }
    
    /**
     * Adds to {@code inferenceOptionsElement} the multicriteria options of the network: the selected type of analysis
     * and the options of unicriterion and of cost-effectiveness analysis.
     */
    protected static void getMulticriteriaOptions(ProbNet probNet, Element inferenceOptionsElement) {
        if (probNet.getInferenceOptions().getMultiCriteriaOptions() != null) {
            Element multicriteriaOptions = new Element(XMLTags.MULTICRITERIA_OPTIONS.toString());
            Element multiCriteriaType = new Element(XMLTags.SELECTED_ANALYSIS_TYPE.toString());
            multiCriteriaType.addContent(XMLWords.ANALYSIS_TYPES.of(
                    probNet.getInferenceOptions().getMultiCriteriaOptions().getMulticriteriaType()));
            multicriteriaOptions.addContent(multiCriteriaType);
            
            getUnicriterionOptions(probNet, multicriteriaOptions);
            getCostEffectivenessOptions(probNet, multicriteriaOptions);
            
            inferenceOptionsElement.addContent(multicriteriaOptions);
        }
    }
    
    /**
     * Adds to {@code multicriteriaOptions} the unicriterion options: the main unit, unless it is a blank, and the
     * unicriterization scale of each criterion; nothing if there is neither.
     */
    protected static void getUnicriterionOptions(ProbNet probNet, Element multicriteriaOptions) {
        boolean haveSomeData = false;
        
        Element unicriterionOptions = new Element(XMLTags.UNICRITERION.toString());
        if (!probNet.getInferenceOptions().getMultiCriteriaOptions().getMainUnit().equals(" ")) {
            Element mainUnit = new Element(XMLTags.UNIT.toString());
            mainUnit.addContent(probNet.getInferenceOptions().getMultiCriteriaOptions().getMainUnit());
            unicriterionOptions.addContent(mainUnit);
            haveSomeData = true;
        }
        
        if (probNet.getDecisionCriteria() != null && !probNet.getDecisionCriteria().isEmpty()) {
            Element scales = new Element(XMLTags.SCALES.toString());
            for (Criterion criterion : probNet.getDecisionCriteria()) {
                Element scale = new Element(XMLTags.SCALE.toString());
                scale.setAttribute(XMLTags.CRITERION.toString(), criterion.getCriterionName());
                scale.setAttribute(XMLTags.VALUE.toString(), String.valueOf(criterion.getUnicriterizationScale()));
                scales.addContent(scale);
            }
            unicriterionOptions.addContent(scales);
            haveSomeData = true;
        }
        if (haveSomeData) {
            multicriteriaOptions.addContent(unicriterionOptions);
        }
    }
    
    /**
     * Adds to {@code multicriteriaOptions} the cost-effectiveness options: the scale and the cost-effectiveness role of
     * each criterion; nothing if the network has no criteria.
     */
    protected static void getCostEffectivenessOptions(ProbNet probNet, Element multicriteriaOptions) {
        if (probNet.getDecisionCriteria() != null && !probNet.getDecisionCriteria().isEmpty()) {
            Element costEffectivenessOptions = new Element(XMLTags.COST_EFFECTIVENESS.toString());
            Element costEffectivenessCriteria = new Element(XMLTags.CE_CRITERIA.toString());
            
            if (probNet.getDecisionCriteria() != null && !probNet.getDecisionCriteria().isEmpty()) {
                Element scales = new Element(XMLTags.SCALES.toString());
                for (Criterion criterion : probNet.getDecisionCriteria()) {
                    Element scale = new Element(XMLTags.SCALE.toString());
                    scale.setAttribute(XMLTags.CRITERION.toString(), criterion.getCriterionName());
                    scale.setAttribute(XMLTags.VALUE.toString(), String.valueOf(criterion.getCeScale()));
                    scales.addContent(scale);
                }
                costEffectivenessOptions.addContent(scales);
            }
            
            for (Criterion criterion : probNet.getDecisionCriteria()) {
                Element costEffectivenessCriterion = new Element(XMLTags.CE_CRITERION.toString());
                costEffectivenessCriterion.setAttribute(XMLTags.CRITERION.toString(), criterion.getCriterionName());
                costEffectivenessCriterion.setAttribute(XMLTags.VALUE.toString(),
                                                        XMLWords.CE_CRITERIA.of(criterion.getCECriterion()));
                costEffectivenessCriteria.addContent(costEffectivenessCriterion);
            }
            costEffectivenessOptions.addContent(costEffectivenessCriteria);
            multicriteriaOptions.addContent(costEffectivenessOptions);
        }
        
    }
    
    /**
     * Adds to {@code inferenceOptionsElement} the temporal options: the horizon, the transition time and the discount
     * of each criterion.
     */
    protected static void getTemporalOptions(ProbNet probNet, Element inferenceOptionsElement) {
        Element temporalOptions = new Element(XMLTags.TEMPORAL_OPTIONS.toString());
        
        Element slices = new Element(XMLTags.SLICES.toString());
        slices.addContent(String.valueOf(probNet.getInferenceOptions().getTemporalOptions().getHorizon()));
        temporalOptions.addContent(slices);
        
        Element transitionTime = new Element(XMLTags.TRANSITION.toString());
        transitionTime.addContent(
                XMLWords.TRANSITION_TIMES.of(probNet.getInferenceOptions().getTemporalOptions().getTransition()));
        temporalOptions.addContent(transitionTime);
        
        Element discounts = new Element(XMLTags.DISCOUNT_RATES.toString());
        for (Criterion criterion : probNet.getDecisionCriteria()) {
            Element discount = new Element(XMLTags.DISCOUNT_RATE.toString());
            discount.setAttribute(XMLTags.CRITERION.toString(), criterion.getCriterionName());
            discount.setAttribute(XMLAttributes.VALUE.toString(), String.valueOf(criterion.getDiscount()));
            discount.setAttribute(XMLAttributes.UNIT.toString(), XMLWords.DISCOUNT_UNITS.of(criterion.getDiscountUnit()));
            discounts.addContent(discount);
        }
        
        temporalOptions.addContent(discounts);
        inferenceOptionsElement.addContent(temporalOptions);
    }
    
    /** Returns the values of {@code table}, each followed by a blank. */
    protected static String getValuesInAString(double[] table) {
        return Arrays.stream(table)
                     .mapToObj(value -> String.valueOf(value) + " ")
                     .collect(Collectors.joining());
    }
    
    /** Returns the name with which the type of the network is written. */
    protected static String getXMLNetworkType(ProbNet probNet) {
        return probNet.getNetworkType().getName();
    }
    
    /**
     * transform a HTML string in a pure String by a full substitution of the
     * special HTML characters "&lt;" and "&gt;" in the equivalent "SymbolLT" and
     * "SymbolGT" Please, pay attention that the equivalent format "&amp;lt;" and
     * "&amp;gt;" are not used here as JDOM is using the character "&amp;" to start a
     * definition of an entity Ref class, so we need to avoid it.
     */
    protected static String htmlToText(String htmlSection) {
        String result = htmlSection;
        result = result.replaceAll("<", XMLValues.SYMBOL_LT.toString());
        result = result.replaceAll(">", XMLValues.SYMBOL_GT.toString());
        return result;
    }
    /**
     * Adds to {@code root}, when the network has the constraint of only discrete or of only continuous variables, the
     * words that the format has for that constraint. They do not depend on the text that the program shows for it.
     */
    protected static void writeVariableType(ProbNet probNet, Element root) {
        XMLValues variableType = probNet.hasConstraintOfClass(OnlyDiscreteVariables.class) ? XMLValues.ONLY_DISCRETE
                                 : probNet.hasConstraintOfClass(OnlyContinuousVariables.class) ? XMLValues.ONLY_CONTINUOUS
                                 : null;
        if (variableType != null) {
            root.addContent(new Element(XMLTags.VARIABLE_TYPE.toString()).setText(variableType.toString()));
        }
    }
    /** Adds to {@code root} the default states of the network. */
    protected static void writeDefaultStates(ProbNet probNet, Element root){
        Element defaultStatesElement = new Element(XMLTags.DEFAULT_STATES.toString());

        State[] states = probNet.getDefaultStates();

        for (State state : states) {
            Element stateElement = new Element(XMLTags.STATE.toString());
            stateElement.setAttribute(XMLAttributes.NAME.toString(), state.getName());
            defaultStatesElement.addContent(stateElement);
        }

        root.addContent(defaultStatesElement);

    }
    
}