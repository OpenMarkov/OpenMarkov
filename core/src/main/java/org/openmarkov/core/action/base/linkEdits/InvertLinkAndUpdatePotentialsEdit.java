/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base.linkEdits;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.graph.Graph;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Inverts the arc between two nodes.
 * <p>
 * Being X -&#62; Y the link that is going to be inverted and being:
 * A: the group of nodes that are parents of X and are not parents of Y,
 * C: the group of nodes that are parents of Y (except X) and are not parents of X, and
 * B the group of parents that X and Y share,
 * <p>
 * The process takes five steps:
 * <p>
 * 1. Calculate P(x, y|a, b, c) through P(x, y|a, b, c) = P(x|a, b) · P(y|x, b, c)
 * Meaning: P(x, y|a, b, c) = pot(x) · pot(y)
 * <p>
 * 2. Calculate P(y|a, b, c) through P(y|a, b, c) = Σ(x) P(x, y|a, b, c).
 * <p>
 * 3. Calculate P(x|a, b, c, y) through P(x|a, b, c, y) = P(x, y|a, b, c) / P(y|a, b, c).
 * <p>
 * 4. Invert the arc and share parents between the nodes.
 * <p>
 * 5. Assign P(y|a, b, c) to node Y and P(x|a, b, c, y) to node X.
 * <p>
 * A link with restrictions or revelation conditions is refused, because the inversion would lose them.
 *
 * @author artasom
 * @author iagoparis - summer 2018
 */
public final class InvertLinkAndUpdatePotentialsEdit extends BaseLinkEdit {
    
    
    // x (parent) node
    private final Node parent;
	// y (child) node
    private final Node child;
	// Parent node's old potentials
	private List<Potential> parentsOldPotentials;
	// Child node's old potentials
	private List<Potential> childsOldPotentials;
    // Parent node's new potentials
    private TablePotential parentNewPotential;
    // Child node's new potentials
    private TablePotential childNewPotential;
    // The links the nodes get when they share their parents
    private List<Link<Node>> sharedParentLinks;
    // The order of the links of the nodes involved, before and after the edit
    private Graph.Order<Node> orderBefore;
    private Graph.Order<Node> orderAfter;

	// Constructor

	/**
	 * @param probNet      the probabilistic network
	 * @param variableFrom the current parent variable
	 * @param variableTo   the current child variable
	 */
    public InvertLinkAndUpdatePotentialsEdit(ProbNet probNet, Variable variableFrom, Variable variableTo) {
        super(probNet, variableFrom, variableTo, true);
        parent = probNet.getNode(this.getVariableFrom());
        child = probNet.getNode(this.getVariableTo());
    }

	// Methods

    /**
     * Refuses the network the edit would leave if it breaks a constraint that the present one meets, counting the
     * inverted link and the links the two nodes get when they share their parents.
     */
    @Override public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
        List<Link<Node>> newLinks = sharedParentLinks(probNet, parent, child);
        if (probNet.getConstraintOfClass(ModelNetworkConstraint.class) instanceof ModelNetworkConstraint constraint) {
            if (!constraint.isLinkInversionAllowed() && !constraint.canEditBeDone(this)) {
                constraintChecker.addException(new ConstraintViolatedException.ModelDoesNotAllowInvertingLink(
                        constraint, getVariableFrom(), getVariableTo()));
            }
            for (Link<Node> link : newLinks) {
                Variable from = link.getFrom().getVariable();
                Variable to = link.getTo().getVariable();
                if (!constraint.isLinkAdditionAllowed()
                        && !constraint.canEditBeDone(new AddLinkEdit(probNet, from, to, true))) {
                    constraintChecker.addException(
                            new ConstraintViolatedException.ModelDoesNotAllowAddingLink(constraint, from, to));
                }
            }
        }
        ProbNet after = probNet.copy();
        Node parentAfter = after.getNode(getVariableFrom());
        Node childAfter = after.getNode(getVariableTo());
        List<Link<Node>> newLinksAfter = sharedParentLinks(after, parentAfter, childAfter);
        after.removeLink(parentAfter, childAfter, true);
        after.addLink(childAfter, parentAfter, true);
        for (Link<Node> link : newLinksAfter) {
            after.addLink(link.getFrom(), link.getTo(), true);
        }
        Map<String, Integer> metBefore = new HashMap<>();
        for (ConstraintViolatedException violation : violations(probNet)) {
            metBefore.merge(violation.toString(), 1, Integer::sum);
        }
        for (ConstraintViolatedException violation : violations(after)) {
            if (metBefore.merge(violation.toString(), -1, Integer::sum) < 0) {
                constraintChecker.addException(violation);
            }
        }
    }

    private static List<ConstraintViolatedException> violations(ProbNet network) {
        ConstraintChecker checker = new ConstraintChecker(network);
        for (PNConstraint constraint : network.getConstraints()) {
            constraint.checkProbNet(network, checker);
        }
        return checker.getViolations();
    }

    /**
     * @return the links that {@code from} and {@code to} get when they share their parents: from each parent of
     * {@code from} that is not a parent of {@code to} to {@code to}, and from each parent of {@code to}, other than
     * {@code from}, that is not a parent of {@code from} to {@code from}
     */
    private static List<Link<Node>> sharedParentLinks(ProbNet network, Node from, Node to) {
        List<Node> parentsOfFrom = network.getParents(from);
        List<Node> parentsOfTo = network.getParents(to);
        List<Link<Node>> links = new ArrayList<>();
        for (Node newParent : parentsOfFrom) {
            if (!parentsOfTo.contains(newParent)) {
                links.add(new Link<>(newParent, to, true));
            }
        }
        for (Node newParent : parentsOfTo) {
            if (!parentsOfFrom.contains(newParent) && newParent != from) {
                links.add(new Link<>(newParent, from, true));
            }
        }
        return links;
    }

    /**
     * Throws {@link DoEditException.LinkWithRestrictionsCannotBeInverted} when the link has restrictions or
     * revelation conditions, which the inversion would lose.
     */
    public void checkTheLinkKeepsNothingToLose() throws DoEditException.LinkWithRestrictionsCannotBeInverted {
        Link<Node> link = probNet.getLink(parent, child, true);
        if (link != null && (link.hasRestrictions()
                || (link.getRevealingStates() != null && !link.getRevealingStates().isEmpty())
                || (link.getRevealingIntervals() != null && !link.getRevealingIntervals().isEmpty()))) {
            throw new DoEditException.LinkWithRestrictionsCannotBeInverted(parent, child, this);
        }
    }

    /**
     * Computes both potentials before changing the network, so that a potential that cannot be turned into a table
     * leaves it as it was.
     */
	@Override protected void doEdit() throws DoEditException {
        checkTheLinkKeepsNothingToLose();
        List<Link<Node>> newLinks = sharedParentLinks(probNet, parent, child);

		List<TablePotential> xyPotentials = new ArrayList<>();
        
        List<Potential> oldPotentialsOfParent = parent.getPotentials();
        List<Potential> oldPotentialsOfChild = child.getPotentials();


		// 1. 	Calculate P(x, y|a, b, c) through P(x, y|a, b, c) = P(x|a, b) · P(y|x, b, c)
		// Meaning: P(x, y|a, b, c) = pot(x) · pot(y)

		// pot(x) are added to xyPotentials
		for (Potential parentsOldPotential : oldPotentialsOfParent) {
            try {
                xyPotentials.add(parentsOldPotential.getCPT());
            } catch (NonProjectablePotentialException e) {
                throw new DoEditException.CannotDoEditException(e, this);
            }
        }

		// pot(y) are added to xyPotentials
		for (Potential childOldPotential : oldPotentialsOfChild) {
            try {
                xyPotentials.add(childOldPotential.getCPT());
            } catch (NonProjectablePotentialException e) {
                throw new DoEditException.CannotDoEditException(e, this);
            }
        }

		// Correct order of variables
		Set<Variable> variables = new LinkedHashSet<>();
		// The first variable from each factor should go before the others
		for (Potential potential: xyPotentials) {
			if (potential.getNumVariables() > 0) {
				variables.add(potential.getVariable(0));
			}
		}
		for (Potential potential : xyPotentials) {
			variables.addAll(potential.getVariables());
		}
		List<Variable> orderedVariables = new ArrayList<>(variables);

		// xyPotentials are multiplied
		TablePotential xyPotentialMultiplied = DiscretePotentialOperations.multiply(xyPotentials);

		// Apply the correction of the order of the variables: Σ(x) P(x, y|a, b, c) = P(a|b, y, c) to Σ(x) P(x, y|a, b, c) = P(y|a, b, c)
		xyPotentialMultiplied = (TablePotential) xyPotentialMultiplied.reorder(new ArrayList<>(orderedVariables));

		// 2. Calculate P(y|a, b, c) through P(y|a, b, c) = Σ(x) P(x, y|a, b, c)
        TablePotential newPotentialOfChild = DiscretePotentialOperations.marginalize(xyPotentialMultiplied, parent.getVariable());
        newPotentialOfChild.setPotentialRole(PotentialRole.CONDITIONAL_PROBABILITY);

		// 3. Calculate P(x|a, b, c, y) through P(x|a, b, c, y) = P(x, y|a, b, c) / P(y|a, b, c)
        TablePotential newPotentialOfParent = DiscretePotentialOperations.divide(xyPotentialMultiplied, newPotentialOfChild);
        newPotentialOfParent = DiscretePotentialOperations.imposeOtherDistributionWhenDistributionIsZero(newPotentialOfParent);
        newPotentialOfParent.setPotentialRole(PotentialRole.CONDITIONAL_PROBABILITY);

        // Nothing has been changed so far
        sharedParentLinks = newLinks;
        parentsOldPotentials = oldPotentialsOfParent;
        childsOldPotentials = oldPotentialsOfChild;
        childNewPotential = newPotentialOfChild;
        parentNewPotential = newPotentialOfParent;
        orderBefore = probNet.linkOrderOf(nodesInvolved());

        probNet.removeLink(parent, child, true);
        probNet.addLink(child, parent, true);
		for (Link<Node> link : sharedParentLinks) {
            probNet.addLink(link.getFrom(), link.getTo(), true);
		}
        child.setPotential(childNewPotential);
        parent.setPotential(parentNewPotential);
        orderAfter = probNet.linkOrderOf(nodesInvolved());
	}

    /** @return the two nodes of the link and the parents that get a new link */
    private Set<Node> nodesInvolved() {
        Set<Node> nodes = new LinkedHashSet<>(List.of(parent, child));
        for (Link<Node> link : sharedParentLinks) {
            nodes.add(link.getFrom());
        }
        return nodes;
    }
	
	@Override public void undo() {
		super.undo();
        probNet.removeLink(child, parent, true);
        probNet.addLink(parent, child, true);
        for (Link<Node> link : sharedParentLinks) {
            probNet.removeLink(link.getFrom(), link.getTo(), true);
        }
        probNet.restoreLinkOrder(orderBefore);
        parent.setPotentials(parentsOldPotentials);
        child.setPotentials(childsOldPotentials);
    }


    @Override public void redo() {
	    setTypicalRedo(false);
        super.redo();
        probNet.removeLink(parent, child, true);
        probNet.addLink(child, parent, true);
        for (Link<Node> link : sharedParentLinks) {
            probNet.addLink(link.getFrom(), link.getTo(), true);
        }
        probNet.restoreLinkOrder(orderAfter);
        parent.setPotential(parentNewPotential);
        child.setPotential(childNewPotential);
    }

	/**
	 * Method to compare two InvertLinkAndUpdatePotentialsEdits comparing the names of
	 * the source and destination variable alphabetically.
	 *
	 * @param obj the edit to compare with
	 * @return result of the comparison
	 */
	public int compareTo(InvertLinkAndUpdatePotentialsEdit obj) {
		int result;

		if ((
                result = variableFrom.getName().compareTo(obj.getVariableFrom().
                                                             getName())
		) != 0)
			return result;
		if ((
                result = variableTo.getName().compareTo(obj.getVariableTo().
                                                           getName())
		) != 0)
			return result;
        return 0;
    }

	@Override public String getOperationName() {
		return "Invert link and update potentials";
	}

	public String toString() {
		return "Invert link and update potentials: " + variableFrom.getName() + "-->" + variableTo.getName() + " ==> " + variableFrom.getName() + "<--" + variableTo.getName();
	}

	@Override public BaseLinkEdit getUndoEdit() {
        return new InvertLinkAndUpdatePotentialsEdit(getProbNet(), getVariableTo(),
                                                     getVariableFrom());
	}

}