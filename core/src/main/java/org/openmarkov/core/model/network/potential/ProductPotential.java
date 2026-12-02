/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.List;

/**
 * Potential associated to supervalue node to indicate that the utility is a
 * product of the utilities of its parents.
 *
 * @author Manuel Arias
 * @author mkpalacio
 * @version 1.0
 */
@PotentialType(names = "Product") public class ProductPotential extends Potential {

    /** A scale or a discount of the product, applied once to it and not to its factors. */
    private double scale = 1.0;
    
    // Constructor
    
    public ProductPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
    }
    
    public ProductPotential(ProductPotential potential) {
        super(potential);
        this.scale = potential.scale;
    }

    public double getScale() {
        return scale;
    }
    
    /**
     * Creates a product potential with the role {@link PotentialRole#CONDITIONAL_PROBABILITY}.
     */
    public ProductPotential(List<Variable> variables) {
        this(variables, PotentialRole.CONDITIONAL_PROBABILITY);
    }
    
    /**
     * Returns whether a product potential makes sense for {@code node}: never in a discrete-event
     * simulation network; otherwise, for a super-value node with the role
     * {@link PotentialRole#UNSPECIFIED}, or for a conditional probability or a policy whose first
     * variable is numeric.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        if (node.getProbNet().getNetworkType() instanceof DESNetworkType) {
            return false;
        }
        boolean suitable = (
                role == PotentialRole.CONDITIONAL_PROBABILITY || role == PotentialRole.POLICY
        ) && variables.getFirst().getVariableType() == VariableType.NUMERIC;
        
        return suitable || (role == PotentialRole.UNSPECIFIED && node.isSuperValueNode());
    }
    
    // Methods
    
    /**
     * Returns the product of the projections of the parents, found in {@code projectedPotentials},
     * multiplied by the scale.
     *
     * @param projectedPotentials Projected potentials
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials)
            throws NonProjectablePotentialException {
        List<Variable> parentVariables = new ArrayList<>(variables);
        parentVariables.remove(getConditionedVariable());
        List<TablePotential> parentPotentials = new ArrayList<>();
        for (Variable parentVariable : parentVariables) {
            parentPotentials.add(findPotentialByVariable(parentVariable, projectedPotentials, evidenceCase,
                                                        inferenceOptions));
        }
        return scaled(DiscretePotentialOperations.multiply(parentPotentials));
    }

    /** @return the product of the parents times the scale, keeping its criterion and strategy trees */
    public TablePotential scaled(TablePotential product) {
        if (scale == 1.0) {
            return product;
        }
        TablePotential factor = new TablePotential(new ArrayList<>(), PotentialRole.CONDITIONAL_PROBABILITY,
                                                   new double[] { scale });
        return DiscretePotentialOperations.multiply(List.of(product, factor));
    }
    
    /**
     * Not supported by this potential.
     *
     * @throws NotSupportedOperationException always.
     */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    @Override public Potential copy() {
        return new ProductPotential(this);
    }

    @Override public void scalePotential(double scale) {
        this.scale *= scale;
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        return super.deepCopy(copyNet);
    }
    
    /** Structural potential with no state-indexed data; returns a copy. */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return copy();
    }

    /** Structural potential with no state-indexed data; returns a copy. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        return copy();
    }
    
}

