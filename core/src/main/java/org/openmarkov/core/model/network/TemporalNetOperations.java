/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.TemporalOptions;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Static operations on temporal networks, such as Markov influence diagrams (MIDs): expanding them over time
 * slices, applying discounts and the transition time to their utilities, and turning an expanded network into an
 * influence diagram.
 */
public class TemporalNetOperations {
    
    private static final Logger logger = LogManager.getLogger(TemporalNetOperations.class);
    
    // Attributes
    /**
     * Vertical separation in pixels between slices.
     */
    private static final double VERTICAL_OFFSET = 0;
    
    /**
     * Horizontal separation between slices
     */
    private static final double MARGIN_BETWEEN_SLICES = 150;
    
    /**
     * When invoking this method, probNet is a copy of the concise net. We add
     * new nodes, links, and potentials to make it a compact net.
     * If some of the slices of the concise net misses a node present in previous slices,
     * adds the node to that slice, with the potential and the links of the previous one shifted.
     * Each «Same as previous» potential of a node whose variable is also in the previous slice is
     * replaced by a copy, shifted to its slice, of the potential it refers to.
     *
     * @param probNet Network, which is modified
     *
     * @return the nodes of the compact network by time slice: element i holds the nodes of slice i
     *
     * @throws UnrecoverableException if a «Same as previous» potential has no earlier potential to copy
     */
    public static List<List<Node>> compactNetwork(ProbNet probNet) {
        List<Variable> withNothingToCopy = withNothingToCopy(probNet);
        if (!withNothingToCopy.isEmpty()) {
            throw new UnrecoverableException(new NotEvaluableNetworkException.NothingToCopy(withNothingToCopy));
        }
        List<List<Node>> classifiedNodes = classifyNodesbySlices(probNet, probNet.getVariables());
        // generate the new nodes of the compact net
        List<Node> generatingNodes = new ArrayList<>();
        List<Node> generatedNodes = new ArrayList<>();
        for (int slice = 0; slice < classifiedNodes.size() - 1; slice++) {
            double sliceWidth = getSliceWidth(classifiedNodes.get(slice));
            List<Node> generatedNodesInThisSlice = new ArrayList<>(classifiedNodes.get(slice).size());
            for (Node generatingNode : classifiedNodes.get(slice)) {
                if (!probNet.containsShiftedVariable(generatingNode.getVariable(), 1)) {
                    Node newNode = probNet
                            .addShiftedNode(generatingNode, 1, sliceWidth + MARGIN_BETWEEN_SLICES, VERTICAL_OFFSET);
                    generatingNodes.add(generatingNode);
                    generatedNodes.add(newNode);
                    generatedNodesInThisSlice.add(newNode);
                } else {
                    // Replace all SameAsPrevious potentials
                    Variable variable = probNet.getShiftedVariable(generatingNode.getVariable(), 1);
                    Node node = probNet.getNode(variable);
                    if (!node.getPotentials().isEmpty() && node.getPotentials().get(0) instanceof SameAsPrevious) {
                        Potential originalPotential = ((SameAsPrevious) node.getPotentials().get(0))
                                .getOriginalPotential(probNet);
                        Potential newPotential = originalPotential.copy();
                        newPotential.shift(probNet,
                                           variable.getTimeSlice() - newPotential.getConditionedVariable()
                                                                                 .getTimeSlice());
                        node.setPotential(newPotential);
                    }
                    
                }
            }
            for (Node node : generatedNodesInThisSlice) {
                classifiedNodes.get(node.getVariable().getTimeSlice()).add(node);
            }
        }
        // assign potentials to the new nodes of the compact net
        Node generatingNode, generatedNode;
        for (int i = 0; i < generatedNodes.size(); i++) {
            generatingNode = generatingNodes.get(i);
            generatedNode = generatedNodes.get(i);
            expandPotentialAndLinks(probNet, generatingNode, generatedNode, 1);
            
        }
        return classifiedNodes;
    }
    
    /** The variables whose relation is «Same as previous» with no earlier cycle to copy, in the order of the cycles. */
    private static List<Variable> withNothingToCopy(ProbNet probNet) {
        return probNet.getNodes().stream()
                      .filter(node -> !node.getPotentials().isEmpty()
                              && node.getPotentials().getFirst() instanceof SameAsPrevious sameAsPrevious
                              && sameAsPrevious.getOriginalPotential(probNet) == null)
                      .map(Node::getVariable)
                      .sorted(Comparator.comparingInt(Variable::getTimeSlice).thenComparing(Variable::getName))
                      .toList();
    }
    
    /**
     * Returns a copy of {@code probNet} completed into a compact network (see {@link #compactNetwork(ProbNet)}) and
     * then expanded, slice after slice, up to the horizon of its temporal options.
     *
     * @param probNet Original network
     *
     * @return expanded network
     */
    public static ProbNet expandNetwork(ProbNet probNet) {
        ProbNet expandedNet = probNet.copy();
        List<List<Node>> classifiedNodes = compactNetwork(expandedNet);
        while (classifiedNodes.size() <= probNet.getInferenceOptions().getTemporalOptions().getHorizon()) {
            generateNextSlice(expandedNet, classifiedNodes);
        }
        return expandedNet;
    }
    
    
    /**
     * Assigns nodes to slices in a collection of slices. Each slice is a
     * collection of nodes.
     *
     * @return the temporal nodes of {@code probNet}: element i holds the nodes of slice i, and is empty if it has none
     */
    private static List<List<Node>> classifyNodesbySlices(ProbNet probNet, List<Variable> variables) {
        int lastSliceIndex = 0;
        // find the index of the last slice
        int timeSlice;
        for (Variable variable : variables) {
            if (variable.isTemporal()) {
                timeSlice = variable.getTimeSlice();
                if (timeSlice > lastSliceIndex) {
                    lastSliceIndex = timeSlice;
                }
            }
        }
        int numSlices = lastSliceIndex + 1;
        // initializes the variable classifiedNodes
        List<List<Node>> classifiedNodes = new ArrayList<>(numSlices);
        for (int slice = 0; slice < numSlices; slice++) {
            classifiedNodes.add(new ArrayList<Node>());
        }
        // assigns each node to its slice
        Variable variable;
        for (Node node : probNet.getNodes()) {
            variable = node.getVariable();
            if (variable.isTemporal()) {
                classifiedNodes.get(variable.getTimeSlice()).add(node);
            }
        }
        return classifiedNodes;
    }
    
    /**
     * Adds to {@code probNet} a new slice that copies the last one of {@code classifiedNodes}, with its potentials
     * and links shifted, and appends the new nodes to {@code classifiedNodes}.
     * Condition: probNet must be a compact net
     */
    private static void generateNextSlice(ProbNet probNet, List<List<Node>> classifiedNodes) {
        List<Node> lastSliceNodes = classifiedNodes.get(classifiedNodes.size() - 1);
        List<Node> newSliceNodes = new ArrayList<>();
        // generates the new nodes
        double sliceWidth = getSliceWidth(lastSliceNodes);
        for (Node generatingNode : lastSliceNodes) {
            Node newNode = probNet
                    .addShiftedNode(generatingNode, 1, sliceWidth + MARGIN_BETWEEN_SLICES, VERTICAL_OFFSET);
            newSliceNodes.add(newNode);
        }
        // generates new slices
        // assign potentials to the new nodes
        Node generatingNode, generatedNode;
        for (int i = 0; i < lastSliceNodes.size(); i++) {
            generatingNode = lastSliceNodes.get(i);
            generatedNode = newSliceNodes.get(i);
            expandPotentialAndLinks(probNet, generatingNode, generatedNode, 1);
            
        }
        classifiedNodes.add(newSliceNodes);
    }
    
    /**
     * Gives {@code newNode}, the copy of {@code oldNode} moved {@code timeDifference} slices, a copy of the first
     * potential of {@code oldNode} shifted by {@code timeDifference}, and adds the links that potential needs. For a
     * decision node without potentials, adds the links from the shifted parents of {@code oldNode} instead.
     * TODO We are assuming that there is only one potential per node. Revise
     */
    private static void expandPotentialAndLinks(ProbNet probNet, Node oldNode, Node newNode, int timeDifference) {
        
        Potential oldPotential;
        // If there is a node that not have any potential, skip
        if (oldNode.getPotentials() != null && !oldNode.getPotentials().isEmpty()) {
            oldPotential = oldNode.getPotentials().get(0);
            
            Potential newPotential;
            if (oldPotential instanceof CycleLengthShift) {
                newPotential = new CycleLengthShift(oldPotential.getShiftedVariables(probNet, timeDifference),
                                                    probNet.getCycleLength());
            } else {
                newPotential = oldPotential.copy();
                newPotential.shift(probNet, timeDifference);
            }
            newNode.addPotential(newPotential);
            newPotential.createDirectedLinks(probNet);
        } else if (oldNode.getPotentials().isEmpty() && oldNode.getNodeType() == NodeType.DECISION) {
            // Create a blueprint potential
            List<Variable> variables = new ArrayList<>();
            variables.add(oldNode.getVariable());
            for (Node parent : oldNode.getParents()) {
                variables.add(parent.getVariable());
            }
            TablePotential blueprint = new TablePotential(variables, PotentialRole.POLICY);
            blueprint.shift(probNet, timeDifference);
            
            // Use the blueprint to create the new links
            blueprint.createDirectedLinks(probNet);
            logger.debug("End of decision links copied");
        }
    }
    
    private static double getSliceWidth(List<Node> nodes) {
        double minX = Double.POSITIVE_INFINITY;
        double maxX = 0.0;
        for (Node node : nodes) {
            if (node.getCoordinateX() > maxX) {
                maxX = node.getCoordinateX();
            }
            if (node.getCoordinateX() < minX) {
                minX = node.getCoordinateX();
            }
        }
        return maxX - minX;
    }
    
    /**
     * Method that receives a node and retrieves all the nodes related to it that belong to other time slices: the
     * nodes of the temporal variables with the same base name
     *
     * @param node Node of reference
     *
     * @return a list with the nodes that belong to other time slices. Null if there no nodes related to other
     * time slices or if the received node is not 'temporal'
     */
    public static List<Node> getRelatedNodesOtherTimeSlices(Node node) {
        // We define the list that will be returned
        List<Variable> listOfRelatedVariables = null;
        // The node can have related variables only if its variable is temporal
        if (node.getProbNet().getVariable(node.getName()).isTemporal()) {
            // If so, we retrieve all the variables of the network as potentially
            // all of the can be related to the node
            listOfRelatedVariables = new ArrayList<>(node.getProbNet().getVariables());
            // and we create a list to store all those variables that are not related to the node
            List<Variable> listOfNotRelatedVariables = new ArrayList<>();
            // we add to this list the variable of the node itself
            listOfNotRelatedVariables.add(node.getVariable());
            // we store the name of the node
            String nodeName = node.getVariable().getBaseName();
            // and then we go through all the potential variables
            for (Variable variable : listOfRelatedVariables) {
                // if the variable being studied is not temporal or does not share its base name with the node
                if (!(variable.isTemporal() && variable.getBaseName().compareTo(nodeName) == 0)) {
                    // it is removed from the list of related variables
                    listOfNotRelatedVariables.add(variable);
                }
            }
            // From the potential list we remove all the variables that are not related to the variable of the node
            listOfRelatedVariables.removeAll(listOfNotRelatedVariables);
            // if the list is empty, the node has no related variables and we reset the list as null
            if (listOfRelatedVariables.isEmpty()) {
                listOfRelatedVariables = null;
            }
        }
        // The nodes of the variables remaining in the list are returned, if any
        if (listOfRelatedVariables == null) {
            return null;
        }
        return node.getProbNet().getNodes(listOfRelatedVariables);
    }
    
    /**
     * Applies the changes necessary to indicate the time at which the transition of states
     * in temporary networks is performed, according to the temporal options of {@code network}: with the transition
     * in the middle of the cycle, the utilities of the first and the last slices are halved (except those of utility
     * nodes whose factor is applied below, see {@link UtilityOperations#getsItsFactorBelow}); with the transition at
     * the beginning, the utilities of slice 0 become zero; and with the transition at the end, those of the last
     * slice become zero. A sum that leaves its factor to a node whose factor is applied below first gets a copy of it
     * ({@link UtilityOperations#separateUtilitiesSharedBySumsAndOthers}).
     *
     * @param network Network to be transformed
     */
    public static void applyTransitionTime(ProbNet network) {
        UtilityOperations.separateUtilitiesSharedBySumsAndOthers(network);
        int numSlices = network.getNodes().stream().filter(node -> node.getVariable().isTemporal())
                               .mapToInt(node -> node.getVariable().getTimeSlice()).max().orElse(0);
        List<Node> utilityNodes = network.getNodes(NodeType.UTILITY);
        TemporalOptions.TransitionTime transitionTime = network.getInferenceOptions()
                                                               .getTemporalOptions()
                                                               .getTransition();
        List<Node> nodesToRemove = new ArrayList<>();
        if (transitionTime == TemporalOptions.TransitionTime.HALF) {
            // Half cycle correction: the first and the last cycle count half
            for (Node utilityNode : utilityNodes) {
                Variable utilityVariable = utilityNode.getVariable();
                if (utilityVariable.isTemporal()
                    && (utilityVariable.getTimeSlice() == 0 || utilityVariable.getTimeSlice() == numSlices)
                    && !UtilityOperations.getsItsFactorBelow(utilityNode)) {
                    Potential potential = utilityNode.getPotentials().get(0).deepCopy(network);
                    try {
                        potential.scalePotential(0.5);
                    } catch (NotSupportedOperationException e) {
                        throw new UnreachableException(e);
                    }
                    utilityNode.setPotential(potential);
                }
            }
        } else if (transitionTime == TemporalOptions.TransitionTime.BEGINNING) {
            // prune zero cycle utilities
            for (Node utilityNode : utilityNodes) {
                if (utilityNode.getVariable().getTimeSlice() == 0) {
                    nodesToRemove.add(utilityNode);
                }
            }
        } else if (transitionTime == TemporalOptions.TransitionTime.END) {
            // Prune last cycle utilities
            for (Node utilityNode : utilityNodes) {
                if (utilityNode.getVariable().getTimeSlice() == numSlices) {
                    nodesToRemove.add(utilityNode);
                }
            }
        }
        for (Node nodeToRemove : nodesToRemove) {
            Potential potential = nodeToRemove.getPotentials().get(0).deepCopy(network);
            try {
                potential.scalePotential(0);
            } catch (NotSupportedOperationException e) {
                throw new UnreachableException(e);
            }
            nodeToRemove.setPotential(potential);
            //			network.removeNode(nodeToRemove);
        }
    }
    
    /**
     * Apply the discounts for all temporal utility nodes in the expanded network: the potential of each one is
     * multiplied by 1 / (1 + discount)^t, where t is its time slice and the discount is that of its criterion adapted
     * to the cycle length. Utility nodes whose factor is applied below (see
     * {@link UtilityOperations#getsItsFactorBelow}) are left as they are, and a sum that leaves its factor to one of
     * them first gets a copy of it ({@link UtilityOperations#separateUtilitiesSharedBySumsAndOthers}).
     *
     * @param probNet Expanded network
     */
    public static void applyDiscountToUtilityNodes(ProbNet probNet) {
        UtilityOperations.separateUtilitiesSharedBySumsAndOthers(probNet);
        // Get the utility nodes of the expanded network
        List<Node> utilityExpandedNodes = probNet.getNodes(NodeType.UTILITY);
        //For each utility Node, applies the discount of its criterion
        for (Node utilityNode : utilityExpandedNodes) {
            Variable utilityVariable = utilityNode.getVariable();
            if (utilityVariable.isTemporal() && !UtilityOperations.getsItsFactorBelow(utilityNode)) {
                // Get a deep copy of the potential. Deep copy re-links the potential to their variaible in the
                // probNet
                Potential potential = utilityNode.getPotentials().get(0).deepCopy(probNet);
                int timeSlice = utilityVariable.getTimeSlice();
                double discount = CycleLength.getTemporalAdjustedDiscount(probNet.getCycleLength().getUnit(),
                                                                          probNet.getCycleLength()
                                                                                 .getValue(), utilityVariable.getDecisionCriterion()
                                                                                                             .getDiscountUnit(),
                                                                          utilityVariable.getDecisionCriterion()
                                                                                         .getDiscount());
                // Get the discount rate
                double discountRate = 1.0 / (Math.pow((1.0 + discount), timeSlice));
                // Scale the potential by the discount rate
                try {
                    potential.scalePotential(discountRate);
                } catch (NotSupportedOperationException e) {
                    throw new UnreachableException(e);
                }
                utilityNode.setPotential(potential);
            }
        }
    }
    
    //	/**
    //	 * TODO - This method is not working, the TreeADDPotential cannot be casted to a TablePotential
    //	 * @param expandedNetwork
    //	 * @param evidence
    //	 * @return
    //	 * @throws NotEvaluableNetworkException
    //	 */
    //	public static ProbNet adaptNetworkforCE(ProbNet expandedNetwork,
    //			EvidenceCase evidence) throws NotEvaluableNetworkException {
    //
    //		// Convert numeric variables
    //		expandedNetwork = ProbNetOperations.convertNumericalVariablesToFS(expandedNetwork, evidence);
    //
    //		// make all utility nodes of the expanded probNet children of the decision criteria node
    //		Variable decisionCriteriaVariable =
    //				new Variable("***CECriteria***", CECriterion.Cost.toString(), CECriterion.Effectiveness.toString());
    //		Node decisionCECriteriaNode = expandedNetwork.addNode(decisionCriteriaVariable, NodeType.DECISION);
    //
    //		for (Node utilityNode : BasicOperations.getTerminalUtilityNodes(expandedNetwork)) {
    //			expandedNetwork.addLink(decisionCECriteriaNode, utilityNode, true);
    //			List<Variable> newPotentialVariables = utilityNode.getPotentials().get(0).getVariables();
    //			newPotentialVariables.add(decisionCriteriaVariable);
    //			TablePotential oldTablePotential = null;
    //			try {
    //				oldTablePotential = utilityNode.getPotentials().get(0).getCPT();
    //			} catch (NonProjectablePotentialException | WrongCriterionException e) {
    //				// TODO Auto-generated catch block
    //				e.printStackTrace();
    //			}
    //			TablePotential decisionCEPotential = new TablePotential(newPotentialVariables, PotentialRole.UTILITY);
    //			double newValues [] = new double[decisionCEPotential.getValues().length];
    //
    //			int startPosition = 0;
    //			if(utilityNode.getVariable().getDecisionCriterion().getCECriterion() == CECriterion.Cost){
    //				startPosition = 0;
    //			}else{
    //				startPosition = oldTablePotential.getValues().length;
    //			}
    //
    //			for(int i = 0; i < oldTablePotential.getValues().length; i++){
    //				newValues[i + startPosition] = oldTablePotential.getValues()[i];
    //			}
    //			utilityNode.setPotential(decisionCEPotential);
    //
    //		}
    //
    //		return expandedNetwork;
    //	}
    
    /** An expanded network, with the findings of the model on its own variables. */
    public record ExpandedNetwork(ProbNet probNet, EvidenceCase evidence) {
    }
    
    /**
     * Expands a copy of {@code probNet} into an influence diagram: the discounts and the time of the transition are
     * applied, the numeric chance variables are turned into finite-states ones (a variable observed in the evidence,
     * extended with the findings that the deterministic potentials force, into a variable with one state), and the
     * Weibull hazards are turned into tables. {@code probNet} is not modified.
     *
     * @param probNet               MID to be expanded
     * @param preResolutionEvidence evidence associated to probNet
     * @param networkName           name given to the expanded network
     *
     * @return expanded network as an influence diagram, and the findings of {@code preResolutionEvidence} on its
     * variables
     *
     * @throws NotSupportedOperationException if probNet is not an MID
     */
    public static ExpandedNetwork expandNetwork(ProbNet probNet, EvidenceCase preResolutionEvidence, String networkName) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        //FIXME hardcoded
        if (!(probNet.getNetworkType() instanceof MIDType)) {
            throw new NotSupportedOperationException("Network has to be an MID");
        }
//		LogManager.getLogger().debug("Expanding");
        ProbNet expandedNetwork = TemporalNetOperations.expandNetwork(probNet.deepCopy());
        expandedNetwork.setName(networkName);
        EvidenceCase evidence = onVariablesOf(expandedNetwork, preResolutionEvidence);
//		LogManager.getLogger().debug("Extending pre-resolution evidence");
        // Extend pre-resolution evidence
        EvidenceCase extendedEvidence = TaskUtilities.extendPreResolutionEvidence(expandedNetwork, evidence);
//		LogManager.getLogger().debug("Applying discounts");
        // Apply discounts and the time of the transition, as the analyses do
        expandedNetwork = TaskUtilities.applyDiscounts(expandedNetwork, true);
        applyTransitionTime(expandedNetwork);
//		LogManager.getLogger().debug("Discretizing non-observerd numeric variables");
        // Discretize non-observed numeric variables
        expandedNetwork = TaskUtilities.discretizeNonObservedNumericVariables(expandedNetwork, extendedEvidence);
        // The discretization copies the network, and turns an observed numeric variable into one of a single state
        evidence = onVariablesOf(expandedNetwork, evidence);
        turnWeibullHazardsIntoTables(expandedNetwork);
        transformToInfluenceDiagram(expandedNetwork);
        return new ExpandedNetwork(expandedNetwork, evidence);
    }
    
    /**
     * Turns each Weibull hazard, also in the branches of a tree, into its table: it takes its cycle from its variables,
     * which lose it in an influence diagram.
     */
    private static void turnWeibullHazardsIntoTables(ProbNet expandedNetwork) throws NonProjectablePotentialException {
        for (Node node : expandedNetwork.getNodes()) {
            List<Potential> potentials = node.getPotentials();
            List<Potential> withTables = new ArrayList<>();
            for (Potential potential : potentials) {
                withTables.add(withWeibullHazardsAsTables(potential));
            }
            if (!withTables.equals(potentials)) {
                node.setPotentials(withTables);
            }
        }
    }
    
    private static Potential withWeibullHazardsAsTables(Potential potential) throws NonProjectablePotentialException {
        if (potential instanceof WeibullHazardPotential) {
            return potential.tableProject(new EvidenceCase(), null);
        }
        if (potential instanceof TreeADDPotential tree) {
            withWeibullHazardsAsTables(tree.getRoot());
        }
        return potential;
    }

    /** Puts a table in place of each Weibull hazard at the end of the branches of {@code question}, at any depth. */
    private static void withWeibullHazardsAsTables(TreeADDQuestion question) throws NonProjectablePotentialException {
        for (TreeADDBranch branch : question.getBranches()) {
            if (branch.isReference()) {
                continue;
            }
            if (branch.getSubtree() != null) {
                withWeibullHazardsAsTables(branch.getSubtree());
            } else if (branch.getLeaf() != null) {
                branch.setLeaf(withWeibullHazardsAsTables(branch.getLeaf()));
            }
        }
    }
    
    /**
     * The findings of {@code evidence} on the variables of {@code expandedNetwork} with the same names; a numeric value
     * on a variable of states is the state with its name. A finding on a cycle beyond the horizon, which the expanded
     * network does not have, is left out.
     */
    private static EvidenceCase onVariablesOf(ProbNet expandedNetwork, EvidenceCase evidence)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        EvidenceCase onExpanded = new EvidenceCase();
        if (evidence == null) {
            return onExpanded;
        }
        for (Finding finding : evidence.getFindings()) {
            Variable variable = expandedNetwork.getVariable(finding.getVariable().getName());
            if (variable != null) {
                if (variable.getVariableType() != VariableType.FINITE_STATES) {
                    onExpanded.addFinding(new Finding(variable, finding.getNumericalValue()));
                } else if (finding.getVariable().getVariableType() == VariableType.FINITE_STATES) {
                    onExpanded.addFinding(new Finding(variable, finding.getStateIndex()));
                } else {
                    onExpanded.addFinding(new Finding(variable,
                                                      variable.getStateIndex(String.valueOf(finding.getNumericalValue()))));
                }
            }
        }
        return onExpanded;
    }

//
//	public static void transformToID(ProbNet expandedNetwork) {
//		for (Node node : expandedNetwork.getNodes()) {
//			Variable variable = node.getVariable();
//			if (variable.isTemporal()) {
//				variable.setName(variable.getBaseName() + " |" + variable.getTimeSlice() + "|");
//				variable.setTimeSlice(Variable.noTemporalTimeSlice);
//			}
//		}
//		try {
//			expandedNetwork.setNetworkType(InfluenceDiagramType.getUniqueInstance());
//		} catch (ConstraintViolatedException e) {
//			e.printStackTrace();
//		}
//
//	}
    
    
    /**
     * As {@link #transformToInfluenceDiagram(ProbNet)}, but a network that does not meet the constraints of an
     * influence diagram throws {@link ConstraintViolatedException}.
     */
    public static void transformToID(ProbNet expandedNetwork) throws ConstraintViolatedException {
        for (Node node : expandedNetwork.getNodes()) {
            Variable variable = node.getVariable();
            if (variable.isTemporal()) {
                variable.setName(variable.getBaseName() + " |" + variable.getTimeSlice() + "|");
                variable.setTimeSlice(Variable.noTemporalTimeSlice);
            }
        }
        expandedNetwork.setNetworkType(InfluenceDiagramType.getUniqueInstance());
    }
    
    /**
     * Transforms an expanded MID into an influence diagram by changing the ProbNet type and
     * setting the node variables as no temporary and changing its name by adding "|" previousTimeSlice "|"
     *
     * @param expandedNetwork an expanded MID
     */
    public static void transformToInfluenceDiagram(ProbNet expandedNetwork) {
        List<Node> temporalNodes = expandedNetwork.getNodes()
                                                  .stream()
                                                  .filter(node -> node.getVariable().isTemporal())
                                                  .toList();
        //Variables are considered not temporal when their timeSlice is Variable.noTemporalTimeSlice=Integer.MIN_VALUE
        temporalNodes.forEach(node -> {
            node.getVariable()
                .setName(node.getVariable().getBaseName() + " |" + node.getVariable().getTimeSlice() + "|");
            node.getVariable().setTimeSlice(Variable.noTemporalTimeSlice);
        });
        try {
            expandedNetwork.setNetworkType(InfluenceDiagramType.getUniqueInstance());
        } catch (ConstraintViolatedException e) {
            throw new UnreachableException(e);
        }
    }
    
    
    //	 TODO - ¿Unused method?
    //	/**
    //	 * Applies a discount to a utility potential with uncertainty
    //	 * @param potential Potential to be discounted
    //	 * @param timeSlice Time slice in which the potential is
    //	 * @param discount Discount of the criterion
    //	 */
    //    public static void applyDiscountToUncertainPotential(Potential potential, int timeSlice, double discount) {
    //        double discountRate = 1.0 / (Math.pow((1.0 + (discount / 100.0)), timeSlice));
    //        if(potential instanceof TablePotential)
    //        {
    //            TablePotential tablePotential = ((TablePotential)potential);
    //            double[] potentialValues = tablePotential.getValues();
    //            if(tablePotential.getUncertainValues() != null)
    //            {
    //                UncertainValue[] uncertaintyTable = tablePotential.getUncertainValues();
    //                for(int j=0; j < uncertaintyTable.length; ++j)
    //                {
    //                    if(uncertaintyTable[j] != null)
    //                    {
    //                        potentialValues[j] = potentialValues[j] * discountRate;
    //                    }
    //                }
    //            }
    //        }else if (potential instanceof TreeADDPotential)
    //        {
    //            TreeADDPotential treeADD = (TreeADDPotential)potential;
    //            for(TreeADDBranch branch : treeADD.getBranches())
    //            {
    //                applyDiscountToUncertainPotential(branch.getPotential(), timeSlice, discount);
    //            }
    //        }
    //    }
    
}
