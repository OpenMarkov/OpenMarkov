package org.openmarkov.core.action.core;

import java.util.ArrayList;
import java.util.List;

import org.openmarkov.core.action.base.MultiStepEdit;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.network.potential.TablePotential;

/**
 * Compound edit that absorbs (marginalizes out) the parents of a node,
 * reconnecting grandparents and updating potentials accordingly. A parent with no other child is removed;
 * for the others only the link to the node is removed. Each step is checked when it is done,
 * after the parents are removed.
 */
@SuppressWarnings("serial") public class AbsorbParentsEdit extends MultiStepEdit {
    private final Node node;
    
    public AbsorbParentsEdit(ProbNet probNet, Node node) {
        super(probNet);
        this.node = node;
    }
    
    @Override
    protected void doMultiStepEdit(StepExecuter stepExecuter) throws DoEditException, ThereIsNoPotentialInNodeException {
        for (PNEdit edit : steps()) {
            stepExecuter.execute(edit);
        }
    }

    /** Removing the parents, linking the grandparents and setting the new potential, in this order. */
    private ArrayList<PNEdit> steps() throws ThereIsNoPotentialInNodeException {
        ArrayList<PNEdit> edits = new ArrayList<>();
        // gets neighbors of this node
        Variable nodeVariable = node.getVariable();
        List<Node> parents = probNet.getParents(node);
        ArrayList<TablePotential> parentsPotential = new ArrayList<>();
        for (Node node : parents) {
            if (node.getPotential() == null)
                throw new ThereIsNoPotentialInNodeException(node.getName());
            try {
                parentsPotential.add(BasicOperations.tableOfAParentToAbsorb(node));
            } catch (NonProjectablePotentialException e) {
                throw new UnreachableException(e);
            }
        }

        Potential potential = BasicOperations.absorbParentPotentials(nodeVariable, node.getPotential(), parentsPotential,
                parents.stream().map(Node::getVariable).toList(), null);
        for (Node parent : parents) {
            PNEdit newEdit;
            if (parent.getChildren().size() > 1) {
                newEdit = new RemoveLinkEdit(probNet, parent.getVariable(), nodeVariable, true, false);
            } else {  // parent.getChildren().size() == 1
                newEdit = new CRemoveNodeEdit(probNet, parent);
            }
            edits.add(newEdit);
        }
        
        for (Variable variable : potential.getVariables()) {
            if (variable != nodeVariable) {
                AddLinkEdit addLinkEdit = new AddLinkEdit(probNet, variable, nodeVariable, true);
                addLinkEdit.setUpdatePotentials(false);
                edits.add(addLinkEdit);
            }
        }
        edits.add(new SetPotentialEdit(node, potential));
        return edits;
    }
}
