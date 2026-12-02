package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.List;

/**
 * A {@link TableWithEvents} for a chance node of a discrete-event simulation network, which can be
 * sampled.
 *  Transition class to be merged with the new structure of tables
 * There have to be at least one Event variable
 * @author cmyago
 * @version 1.0 -24/03/2019- -cmyago -
 * @version 1.1 -24/08/2019 - renamed to TransitionTable and added the possibility of incompatible combinations
 * @version 1.2 -25/04/2020 - changed sampling method
*/


@PotentialType(names = "TransitionTable")
public class TransitionTablePotential extends TableWithEvents implements DESSimulablePotential {



    public TransitionTablePotential(List<Variable> variables, PotentialRole role) {

        super(variables, role);

    }


    //TODO
    public TransitionTablePotential(TransitionTablePotential potential) {
        super(potential);
    }

    public TransitionTablePotential(List<Variable> variables) {
        this(variables,PotentialRole.CONDITIONAL_PROBABILITY);
    }

    /** A copy has to be a transition table too: the one of the parent class cannot be sampled. */
    @Override public Potential copy() {
        return new TransitionTablePotential(this);
    }

    /**
     * Returns a copy with {@code variable} added as a parent, in which each state of the new parent gets
     * the values that the node had (error 99). With a table of functions, a numeric variable or a
     * variable that is already a parent, returns what {@link Potential#addVariable} returns.
     */
    @Override public Potential addVariable(Variable variable) {
        if (!keepsItsValuesWithOrWithout(variable) || variables.subList(1, variables.size()).contains(variable)) {
            return super.addVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.add(variable);
        return withParents(newVariables);
    }

    /**
     * Returns a copy without the parent {@code variable}; the values kept are those with the removed
     * parent in its first state (error 99). If {@code variable} is not a parent, or with a table of
     * functions or a numeric variable, returns what {@link Potential#removeVariable} returns.
     */
    @Override public Potential removeVariable(Variable variable) {
        int parent = variables.lastIndexOf(variable);
        if (parent < 1 || !keepsItsValuesWithOrWithout(variable)) {
            return super.removeVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.remove(parent);
        return withParents(newVariables);
    }


    /**
     * Returns whether {@code node} is a chance node of a discrete-event simulation network, its
     * variable is finite-states and at least one of its parents is an event.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
//For using it with utility nodes
//        boolean variableSuitable= variables.get(0).getVariableType()==VariableType.FINITE_STATES;
        //10/01/2023 FIXME Provisional; Potential for DESnets
        if (!(node.getProbNet().getNetworkType() instanceof DESNetworkType)) return false;
        //TransitionTablePotential is only for CHANCE nodes
        boolean variableSuitable= ( (node.getNodeType() == NodeType.CHANCE) && (variables.get(0).getVariableType() == VariableType.FINITE_STATES)
        &&  variables.subList(1,variables.size()).stream().anyMatch(variable -> variable.getVariableType() ==VariableType.EVENT));
        //return (variableSuitable && eventSuitable);
        return variableSuitable;
    }


    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        return tablePotential.sampleConditionedVariable(randomNumbers,convert(parents));
    }

}

