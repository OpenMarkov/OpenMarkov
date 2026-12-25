/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.exception;

import net.sourceforge.jeval.EvaluationException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;

import java.math.BigDecimal;
import java.util.List;

/**
 * Thrown when the {@code Potential} cannot be projected into a set of
 * {@code TablePotential}s given the evidence supplied.
 */
//TODO: Almost every exception of this class is wrapped into an UnrecheableException,
// or shown with JOptionPanel, leading to further bugs. This might be a RuntimeException.
public abstract sealed class NonProjectablePotentialException extends OpenMarkovException {

    /** Names the relation as the user knows it: the node that has it and its type. */
    private static String describe(Potential potential) {
        Variable variable = potential.getConditionedVariable();
        String type = PotentialUtils.getPotentialName(potential.getClass());
        return (variable == null ? "A relation without variables" : "The relation of " + variable.getName())
                + (type.isEmpty() ? "" : " (" + type + ")");
    }

    /** A utility node whose utility function is being computed has a potential that is neither a sum nor a product. */
    public static final class SuperValueMustBeSumOrProduct extends NonProjectablePotentialException {
        public SuperValueMustBeSumOrProduct(Potential potential) {
            this.potential = potential;
        }
        
        public final Potential potential;
    }
    
    /** A potential that cannot be projected as a table. */
    public static final class PotentialCannotBeConvertedToATable extends NonProjectablePotentialException {
        public PotentialCannotBeConvertedToATable(Potential potential) {
            this.potential = potential;
            this.relation = describe(potential);
        }
        
        public final Potential potential;
        public final String relation;
    }
    
    /** A numeric variable with a uniform distribution has no value to compute with until it gets a finding. */
    public static final class NumericVariableNeedsAFinding extends NonProjectablePotentialException {
        public NumericVariableNeedsAFinding(Variable variable) {
            this.variable = variable;
        }

        public final Variable variable;
    }

    /**
     * A finding on a numeric node whose relation is a distribution that cannot give its density at the observed
     * value: the finding could not tell anything about the parents of the node.
     */
    public static final class DensityCannotBeCalculated extends NonProjectablePotentialException {
        public DensityCannotBeCalculated(Variable variable, String distribution) {
            this.variable = variable;
            this.distribution = distribution;
        }

        public final Variable variable;
        public final String distribution;
    }

    /**
     * A finding on a numeric node at a value where the density of its distribution is infinite, in some
     * configuration of its parents, such as a gamma of shape below 1 at 0: how much each configuration weighs
     * cannot be told.
     */
    public static final class DensityIsInfinite extends NonProjectablePotentialException {
        public DensityIsInfinite(Variable variable, String distribution, double value) {
            this.variable = variable;
            this.distribution = distribution;
            this.value = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
        }

        public final Variable variable;
        public final String distribution;
        /** The observed value, as the message writes it. */
        public final String value;
    }

    /**
     * A finding on a numeric node whose distribution, in some configuration of its parents, has parameters that do
     * not make a distribution, such as a normal of deviation 0.
     */
    public static final class ParametersAreNotADistribution extends NonProjectablePotentialException {
        /**
         * @param where      the configuration of the parents, such as "with Disease = absent, ", or "" if there are
         *                   no parents
         * @param parameters the parameters, such as "mu = 5 and sigma = 0"
         */
        public ParametersAreNotADistribution(Variable variable, String distribution, String where, String parameters) {
            this.variable = variable;
            this.distribution = distribution;
            this.where = where;
            this.parameters = parameters;
        }

        public final Variable variable;
        public final String distribution;
        public final String where;
        public final String parameters;
    }

    /** The rate of a hazard taken as the rate itself, not as its logarithm, is negative in a configuration of the parents. */
    public static final class HazardRateIsNegative extends NonProjectablePotentialException {
        /**
         * @param where the values of the parents, such as "with Age = 65 and Sex = 1, ", or "" if there are none
         */
        public HazardRateIsNegative(Variable variable, String where, String rate) {
            this.variable = variable;
            this.where = where;
            this.rate = rate;
        }

        public final Variable variable;
        public final String where;
        public final String rate;
    }

    /** The value of the parent Lambda, which a simulation takes as the rate of a hazard, is negative. */
    public static final class HazardLambdaIsNegative extends NonProjectablePotentialException {
        public HazardLambdaIsNegative(Variable variable, String lambda) {
            this.variable = variable;
            this.lambda = lambda;
        }

        public final Variable variable;
        public final String lambda;
    }

    /** The probability that a hazard gives for a cycle is not between 0 and 1. */
    public static final class HazardIsNotAProbability extends NonProjectablePotentialException {
        /**
         * @param where the values of the parents, such as "with Age = 65 and Sex = 1, ", or "" if there are none
         */
        public HazardIsNotAProbability(Variable variable, String where, String time, String probability) {
            this.variable = variable;
            this.where = where;
            this.time = time;
            this.probability = probability;
        }

        public final Variable variable;
        public final String where;
        public final String time;
        public final String probability;
    }

    /** A utility node has no numbers: its relation is the uniform one it was created with. */
    public static final class UtilityIsNotDefined extends NonProjectablePotentialException {
        public UtilityIsNotDefined(Variable utilityVariable) {
            this.utilityVariable = utilityVariable;
        }

        public final Variable utilityVariable;
    }

    /** A generalized linear model that lacks a covariate it must have. */
    public static final class MissingMandatoryCovariate extends NonProjectablePotentialException {
        public MissingMandatoryCovariate(Potential potential, String covariate) {
            this.potential = potential;
            this.covariate = covariate;
        }

        public final Potential potential;
        public final String covariate;
    }

    /**
     * A generalized linear model whose number of coefficients differs from its number of covariates: it needs exactly
     * one coefficient per covariate.
     */
    public static final class CoefficientsDoNotMatchCovariates extends NonProjectablePotentialException {
        public CoefficientsDoNotMatchCovariates(Potential potential, int coefficientCount, int covariateCount) {
            this.potential = potential;
            this.coefficientCount = coefficientCount;
            this.covariateCount = covariateCount;
        }

        public final Potential potential;
        public final int coefficientCount;
        public final int covariateCount;
    }

    /** A potential that cannot be projected as a table because one of its variables is numeric and has no finding. */
    public static final class PotentialCannotBeConvertedToATableDueToVariable extends NonProjectablePotentialException {
        public PotentialCannotBeConvertedToATableDueToVariable(Potential potential, Variable variable) {
            this.potential = potential;
            this.variable = variable;
            this.relation = describe(potential);
        }
        
        public final Potential potential;
        public final Variable variable;
        public final String relation;
    }
    
    /** A potential that cannot be projected because the evidence has no finding on one of its variables. */
    public static final class MissingVariableInEvidence extends NonProjectablePotentialException {
        public MissingVariableInEvidence(Variable variable, EvidenceCase evidenceCase) {
            this.variable = variable;
            this.evidenceCase = evidenceCase;
        }
        
        public final Variable variable;
        public final EvidenceCase evidenceCase;
    }
    
    /**
     * A potential that cannot be projected without a finding on a numeric variable, such as the time variable of a
     * hazard or the root variable of a tree, and the evidence has none.
     */
    public static final class MissingEvidenceInVariable extends NonProjectablePotentialException {
        public MissingEvidenceInVariable(Potential potential, Variable timeVariable) {
            this.potential = potential;
            this.timeVariable = timeVariable;
        }
        
        public final Potential potential;
        public final Variable timeVariable;
    }
    
    /** The finding on the numeric root variable of a tree falls in none of its branches. */
    public static final class TopVariableNotInDomain extends NonProjectablePotentialException {
        public TopVariableNotInDomain(TreeADDPotential treeADDPotential, List<TreeADDBranch> branches) {
            this.treeADDPotential = treeADDPotential;
            this.branches = branches;
        }
        
        public final TreeADDPotential treeADDPotential;
        public final List<TreeADDBranch> branches;
    }
    
    //TODO: Only used once and wrapped into an UnrecheableException, this might be a RuntimeException.
    /** A formula that cannot be evaluated, or whose value is a number that is not finite. */
    public static final class CannotEvaluate extends NonProjectablePotentialException {
        public CannotEvaluate(String elementToEvaluate, EvaluationException evaluationException) {
            this.elementToEvaluate = elementToEvaluate;
            this.evaluationException = evaluationException;
        }
        
        public CannotEvaluate(VariableExpression elementToEvaluate, EvaluationException evaluationException) {
            this.elementToEvaluate = elementToEvaluate.toString();
            this.evaluationException = evaluationException;
        }
        
        public final String elementToEvaluate;
        public final EvaluationException evaluationException;
    }
    
    /** A formula refers to a variable that has no value to put in it. */
    public static final class CannotResolveVariable extends NonProjectablePotentialException {
        public CannotResolveVariable(String reference) {
            this.reference = reference;
        }
        
        public final String reference;
    }
}
