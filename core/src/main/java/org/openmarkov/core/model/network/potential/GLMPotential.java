/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.expression.ReferencedExpression;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.NormalFunction;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Generalised Linear Model potential: a linear combination of covariates, which are expressions on
 * the parents, each with its coefficient; each subclass turns the combination into its result. The
 * coefficients may be uncertain, with a covariance matrix or its Cholesky decomposition.
 */
public abstract class GLMPotential extends Potential {
    /**
     * Covariates
     */
    protected VariableExpression[] covariates;
    /**
     * Coefficients for the parameters of the function
     */
    protected double[] coefficients;
    /**
     * Coefficients drawn by {@link #sample}; when not {@code null}, projection uses them instead of
     * {@link #coefficients}.
     */
    protected double[] sampledCoefficients;
    /**
     * Covariance matrix of the coefficients, as its lower triangle written row by row
     */
    protected double[] covarianceMatrix = null;
    /**
     * Cholesky decomposition of the covariance matrix, as its lower triangle written row by row
     */
    protected double[] choleskyDecomposition = null;
    
    /** Creates a potential with the covariate Constant and one covariate per parent, all with coefficient 0. */
    public GLMPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        this.sampledCoefficients = null;
        setCovariates(getDefaultCovariates(variables, role));
        setCoefficients(new double[covariates.length]);
    }
    
    public GLMPotential(List<Variable> variables, PotentialRole role, VariableExpression[] covariates, double[] coefficients) {
        super(variables, role);
        this.sampledCoefficients = null;
        setCoefficients(coefficients);
        setCovariates(covariates);
    }
    
    /**
     * @param uncertaintyMatrix the covariance matrix of the coefficients or, if {@code matrixType} is
     *                          {@code CHOLESKY}, its Cholesky decomposition
     */
    public GLMPotential(List<Variable> variables, PotentialRole role, VariableExpression[] covariates, double[] coefficients,
                        double[] uncertaintyMatrix, MatrixType matrixType) {
        this(variables, role, covariates, coefficients);
        if (matrixType == MatrixType.COVARIANCE) {
            this.covarianceMatrix = uncertaintyMatrix;
            this.choleskyDecomposition = calculateCholesky(uncertaintyMatrix);
        } else {
            this.choleskyDecomposition = uncertaintyMatrix;
        }
    }
    
    public GLMPotential(List<Variable> variables, PotentialRole role, VariableExpression[] covariates, double[] coefficients,
                        double[] covarianceMatrix) {
        this(variables, role, covariates, coefficients, covarianceMatrix, MatrixType.COVARIANCE);
    }
    
    public GLMPotential(GLMPotential potential) {
        super(potential);
        setCovariates(potential.covariates.clone());
        setCoefficients(potential.coefficients.clone());
        if (potential.covarianceMatrix != null) {
            setCovarianceMatrix(potential.covarianceMatrix.clone());
        } else if (potential.choleskyDecomposition != null) {
            setCholeskyDecomposition(potential.choleskyDecomposition.clone());
        }
        sampledCoefficients = potential.sampledCoefficients;
        
    }
    
    private static double[] calculateCholesky(double[] covarianceMatrix) {
        double[] cholesky = null;
        if (covarianceMatrix != null) {
            // Cholesky decomposition using the the Cholesky–Banachiewicz
            // algorithm
            cholesky = new double[covarianceMatrix.length];
            // Solve quadratic equation to get n, the number of coefficients
            int n = (int) (Math.sqrt(covarianceMatrix.length * 8 + 1) - 1) / 2;
            double[] diagonals = new double[n];
            int[] firstIndexOfRow = new int[n];
            int index = 0;
            for (int i = 0; i < n; ++i) {
                double sumOfSquares = 0.0;
                firstIndexOfRow[i] = index;
                for (int j = 0; j <= i; ++j) {
                    if (i == j) {
                        diagonals[i] = Math.sqrt(covarianceMatrix[index] - sumOfSquares);
                        cholesky[index] = diagonals[i];
                    } else {
                        double sumOfMul = 0.0;
                        for (int k = 0; k < j; ++k) {
                            sumOfMul += cholesky[firstIndexOfRow[i] + k] * cholesky[firstIndexOfRow[j] + k];
                        }
                        double rest = covarianceMatrix[index] - sumOfMul;
                        // A coefficient without uncertainty has a zero in the diagonal
                        cholesky[index] = rest == 0 ? 0 : rest / diagonals[j];
                    }
                    sumOfSquares += Math.pow(cholesky[index], 2);
                    ++index;
                }
            }
        }
        return cholesky;
    }
    
    public static VariableExpression[] getMandatoryCovariates() {
        return new VariableExpression[]{VariableExpression.Common.CONSTANT};
    }

    /** The covariates this kind of potential cannot be computed without. */
    public VariableExpression[] getMandatoryCovariatesOfThisPotential() {
        return getMandatoryCovariates();
    }

    /**
     * @return the position of a mandatory covariate
     * @throws InvalidArgumentException naming the covariate, if the potential lacks it
     */
    protected int indexOfMandatory(VariableExpression covariate) {
        for (int i = 0; i < covariates.length; i++) {
            if (covariates[i].asStringExpression().equals(covariate.asStringExpression())) {
                return i;
            }
        }
        throw new InvalidArgumentException(covariate.asStringExpression(), "covariates",
                "the potential lacks this covariate, which it needs");
    }
    
    protected static VariableExpression[] getDefaultCovariates(List<Variable> variables, PotentialRole role) {
        return getDefaultCovariates(variables, role, getMandatoryCovariates());
    }
    
    /** Returns {@code mandatoryCovariates} followed by one covariate per parent (every variable but the first). */
    protected static VariableExpression[] getDefaultCovariates(List<Variable> variables, PotentialRole role,
                                                               VariableExpression[] mandatoryCovariates) {
        int firstParentIndex = 1;
        VariableExpression[] covariates = new VariableExpression[mandatoryCovariates.length + variables.size() - firstParentIndex];
        
        int j = 0;
        while (j < mandatoryCovariates.length) {
            covariates[j] = mandatoryCovariates[j];
            ++j;
        }
        for (int i = firstParentIndex; i < variables.size(); ++i) {
            covariates[j++] = variables.get(i).asVariableExpression();
        }
        return covariates;
    }
    
    public VariableExpression[] getCovariates() {
        return covariates;
    }
    
    public void setCovariates(VariableExpression[] covariates) {
        this.covariates = covariates;
    }
    
    public double[] getCoefficients() {
        return coefficients;
    }
    
    /** The sampled coefficients, or those of the relation if it has not been sampled. */
    protected double[] coefficientsInUse() {
        return sampledCoefficients == null ? coefficients : sampledCoefficients;
    }
    
    public void setCoefficients(double[] coefficients) {
        this.coefficients = coefficients;
    }
    
    public double getConstant() {
        return coefficients[indexOfMandatory(VariableExpression.Common.CONSTANT)];
    }
    
    public void setConstant(double constant) {
        this.coefficients[indexOfMandatory(VariableExpression.Common.CONSTANT)] = constant;
    }
    
    public double[] getCovarianceMatrix() {
        return covarianceMatrix;
    }
    
    /** Sets the covariance matrix and computes its Cholesky decomposition. */
    public void setCovarianceMatrix(double[] covarianceMatrix) {
        this.covarianceMatrix = covarianceMatrix;
        this.choleskyDecomposition = calculateCholesky(covarianceMatrix);
    }
    
    public double[] getCholeskyDecomposition() {
        return choleskyDecomposition;
    }
    
    /** Gives the uncertainty as a Cholesky decomposition, in place of the covariance matrix there may be. */
    public void setCholeskyDecomposition(double[] choleskyDecomposition) {
        this.covarianceMatrix = null;
        this.choleskyDecomposition = choleskyDecomposition;
    }
    
    @Override public boolean isUncertain() {
        return this.covarianceMatrix != null || this.choleskyDecomposition != null;
    }
    
    /**
     * Projects the generalized linear model onto the evidence by resolving each parent
     * variable to a numeric value (from the evidence or defaulted) and delegating to the
     * subclass-specific {@code tableProject} that evaluates the covariates and coefficients.
     * The sampled coefficients are used if there are any.
     * Throws {@link NonProjectablePotentialException} if the numbers of coefficients and
     * covariates differ, if a mandatory covariate is missing, or if a parent without evidence
     * is numeric.
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException {
        double[] coefficients = coefficientsInUse();
        // One coefficient per covariate, checked here because this is the one place every
        // subclass goes through. Their projection loops walk the coefficients while indexing the
        // covariates, so without this a mismatch either throws ArrayIndexOutOfBoundsException from
        // inside the loop (more coefficients) or, worse, silently drops the covariates that have
        // no coefficient (fewer). Neither says what is actually wrong.
        if (coefficients.length != covariates.length) {
            throw new NonProjectablePotentialException.CoefficientsDoNotMatchCovariates(this, coefficients.length,
                                                                                       covariates.length);
        }
        for (VariableExpression mandatory : getMandatoryCovariatesOfThisPotential()) {
            if (Arrays.stream(covariates).noneMatch(c -> c.asStringExpression().equals(mandatory.asStringExpression()))) {
                throw new NonProjectablePotentialException.MissingMandatoryCovariate(this, mandatory.asStringExpression());
            }
        }
        List<Variable> evidencelessVariables = new ArrayList<>();
        Map<Variable, String> variableValues = new HashMap<>();
        int firstParentVariableIndex = 1;
        for (int i = firstParentVariableIndex; i < variables.size(); ++i) {
            Variable variable = variables.get(i);
            if (evidenceCase == null || !evidenceCase.contains(variable)) {
                if (variable.getVariableType() == VariableType.NUMERIC) {
                    throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATableDueToVariable(this, variable);
                }
                evidencelessVariables.add(variable);
                variableValues.put(variable, "0.0");
            } else {
                double numericValue;
                Finding finding = evidenceCase.getFinding(variable);
                if (variable.getVariableType() == VariableType.NUMERIC
                        || variable.getVariableType() == VariableType.DISCRETIZED) {
                    numericValue = finding.getNumericalValue();
                } else {
                    int index = evidenceCase.getFinding(variable).getStateIndex();
                    numericValue = index;
                    try {
                        numericValue = Double.parseDouble(variable.getStates()[index].getName());
                    } catch (NumberFormatException e) {
                        // ignore
                    }
                }
                variableValues.put(variable, ReferencedExpression.toExpression(numericValue));
            }
        }
        return tableProject(evidenceCase, inferenceOptions, coefficients, covariates, evidencelessVariables, variableValues);
    }
    
    /**
     * Computes the projected table from {@code coefficients} and {@code covariates}.
     * {@code variableValues} holds the value of each parent with a finding; the table ranges over
     * the parents in {@code evidencelessVariables}.
     */
    protected abstract TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                   double[] coefficients, VariableExpression[] covariates, List<Variable> evidencelessVariables,
                                                   Map<Variable, String> variableValues) throws NonProjectablePotentialException;
    
    /**
     * Returns a copy of this potential whose coefficients are drawn from the uncertainty of the coefficients; this
     * potential is not changed. Without uncertainty, returns this potential.
     */
    @Override public Potential sample(Random randomGenerator) {
        if (choleskyDecomposition != null) {
            double[] drawnCoefficients = new double[coefficients.length];
            
            NormalFunction normalDistribution = new NormalFunction(0, 1);
            double[] normalSamples = new double[coefficients.length];
            for (int i = 0; i < normalSamples.length; ++i) {
                double sample = normalDistribution.getSample(randomGenerator);
                normalSamples[i] = sample;
            }
            
            int index = 0;
            for (int i = 0; i < coefficients.length; ++i) {
                double value = 0.0;
                for (int j = 0; j <= i; ++j) {
                    value += choleskyDecomposition[index] * normalSamples[j];
                    index++;
                }
                drawnCoefficients[i] = value + coefficients[i];
            }
            GLMPotential sampled = (GLMPotential) copy();
            sampled.sampledCoefficients = drawnCoefficients;
            return sampled;
        }
        return this;
    }
    
    protected static String processCovariate(String covariate, List<Variable> variables) {
        String processedCovariate = covariate;
        for (int i = 0; i < variables.size(); ++i) {
            Variable variable = variables.get(i);
            if (processedCovariate.contains("{" + variable.getName() + "}")) {
                processedCovariate = processedCovariate.replace("{" + variable.getName() + "}", "#{v" + i + "}");
            }
            if (processedCovariate.contains(variable.getName())) {
                processedCovariate = processedCovariate.replace(variable.getName(), "#{v" + i + "}");
            }
        }
        return processedCovariate;
    }
    
    protected static String[] unprocessCovariates(List<Variable> variables, String[] processedCovariates) {
        String[] covariates = processedCovariates.clone();
        for (int j = 0; j < covariates.length; ++j) {
            for (int i = 0; i < variables.size(); ++i) {
                String processedVariableName = "#{v" + i + "}";
                if (covariates[j].equals(processedVariableName)) {
                    covariates[j] = variables.get(i).getName();
                } else if (covariates[j].contains(processedVariableName)) {
                    covariates[j] = covariates[j]
                            .replace(processedVariableName, "{" + variables.get(i).getName() + "}");
                }
            }
        }
        return covariates;
    }
    
    /** Returns the position of the covariate Constant, or -1 if there is none. */
    protected static int getConstantIndex(VariableExpression[] covariates) {
        int constantIndex = -1;
        int i = 0;
        while (i < covariates.length && constantIndex == -1) {
            if (covariates[i].asStringExpression().equals(VariableExpression.Common.CONSTANT.asStringExpression())) {
                constantIndex = i;
            }
            ++i;
        }
        return constantIndex;
    }
    
    /**
     * Returns a copy of this potential with {@code variable} as a new parent and as a new covariate whose coefficient is
     * 0, with no uncertainty. If it already has the variable, it does what {@link Potential#addVariable} does.
     */
    @Override public Potential addVariable(Variable variable) {
        if (variables.contains(variable)) {
            return super.addVariable(variable);
        }
        GLMPotential newPotential = (GLMPotential) copy();
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.add(variable);
        newPotential.setVariables(newVariables);
        newPotential.covariates = Arrays.copyOf(covariates, covariates.length + 1);
        newPotential.covariates[covariates.length] = variable.asVariableExpression();
        newPotential.coefficients = Arrays.copyOf(coefficients, coefficients.length + 1);
        newPotential.covarianceMatrix = withARowOfZeros(covarianceMatrix, covariates.length);
        newPotential.choleskyDecomposition = withARowOfZeros(choleskyDecomposition, covariates.length);
        newPotential.sampledCoefficients = null;
        return newPotential;
    }

    /** The lower triangle {@code matrix}, of order {@code order}, with a last row of zeros; null if it is null. */
    private static double[] withARowOfZeros(double[] matrix, int order) {
        return matrix == null ? null : Arrays.copyOf(matrix, matrix.length + order + 1);
    }

    /** {@inheritDoc} The covariates follow: they keep the variables they are written on. */
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        if (covariates != null) {
            VariableExpression[] replaced = new VariableExpression[covariates.length];
            for (int i = 0; i < covariates.length; i++) {
                replaced[i] = covariates[i].replacing(oldVariable, variable);
            }
            covariates = replaced;
        }
    }
    
    /**
     * Replaces the numeric parent of the same name and, with it, the variable that the covariates are written on: a
     * covariate holds that variable, which otherwise would be found only by its name, and the name changes when an
     * expanded network becomes an influence diagram (error 71).
     */
    @Override public void replaceNumericVariable(Variable convertedParentVariable) {
        super.replaceNumericVariable(convertedParentVariable);
        if (covariates == null) {
            return;
        }
        Map<Variable, Variable> replacements = new HashMap<>();
        for (VariableExpression covariate : covariates) {
            for (Variable reference : covariate.references()) {
                if (reference.getName().equals(convertedParentVariable.getName())) {
                    replacements.put(reference, convertedParentVariable);
                }
            }
        }
        for (int i = 0; i < covariates.length; i++) {
            covariates[i] = covariates[i].replacing(replacements);
        }
    }
    
    /** Shifts the variables and, with them, the ones the covariates are written on. */
    @Override public void shift(ProbNet probNet, int timeDifference) {
        List<Variable> before = new ArrayList<>(variables);
        super.shift(probNet, timeDifference);
        if (covariates == null) {
            return;
        }
        Map<String, String> shiftedNames = new HashMap<>();
        for (int i = 0; i < before.size(); i++) {
            shiftedNames.put(before.get(i).getName(), variables.get(i).getName());
        }
        VariableExpression[] shifted = new VariableExpression[covariates.length];
        for (int i = 0; i < covariates.length; i++) {
            String expression = covariates[i].asStringExpression();
            String withShiftedNames = REFERENCE.matcher(expression).replaceAll(reference -> Matcher.quoteReplacement(
                    "{" + shiftedNames.getOrDefault(reference.group(1), reference.group(1)) + "}"));
            shifted[i] = withShiftedNames.equals(expression) ? covariates[i]
                    : new VariableExpression(variables, withShiftedNames);
        }
        covariates = shifted;
    }

    /** A variable in an expression: its name between braces. */
    private static final Pattern REFERENCE = Pattern.compile("\\{([^{}]+)\\}");
    
    protected abstract TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                         double[] coefficients, String[] covariates, List<Variable> evidencelessVariables,
                                                         Map<String, String> variableValues) throws NonProjectablePotentialException;
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        GLMPotential potential = (GLMPotential) super.deepCopy(copyNet);
        if (this.choleskyDecomposition != null) {
            potential.choleskyDecomposition = this.choleskyDecomposition.clone();
        }
        
        if (this.coefficients != null) {
            potential.coefficients = this.coefficients.clone();
        }
        
        if (this.covarianceMatrix != null) {
            potential.covarianceMatrix = this.covarianceMatrix.clone();
        }
        
        if (this.covariates != null) {
            // A covariate holds the variables it is written on, which must be those of the copy, as the potential's
            // (error 71)
            Map<Variable, Variable> toTheCopy = new HashMap<>();
            for (VariableExpression covariate : this.covariates) {
                for (Variable reference : covariate.references()) {
                    Variable copied = copyNet.getVariable(reference.getName());
                    if (copied != null) {
                        toTheCopy.put(reference, copied);
                    }
                }
            }
            potential.covariates = new VariableExpression[this.covariates.length];
            for (int i = 0; i < this.covariates.length; i++) {
                potential.covariates[i] = this.covariates[i].replacing(toTheCopy);
            }
        }
        
        if (sampledCoefficients != null) {
            potential.sampledCoefficients = this.sampledCoefficients.clone();
        }
        
        return potential;
    }

    /**
     * Why the states of a parent cannot be put in another order in a relation that takes the position of a state that
     * is not named with a number as its value; {@code null} when they can, and for a variable that is not a parent.
     */
    protected @Nullable String whyTheStatesOfAParentCannotBeReordered(Variable variable) {
        if (variables.indexOf(variable) < 1 || variable.getVariableType() == VariableType.NUMERIC
                || Arrays.stream(variable.getStates()).allMatch(state -> isANumber(state.getName()))) {
            return null;
        }
        return "the states of " + variable.getName() + " cannot be put in another order while "
                + getConditionedVariable().getName() + " has a relation of type "
                + PotentialUtils.getPotentialName(getClass()) + ", because that relation takes the position of a"
                + " state that is not named with a number as its value, so its result depends on the order of the"
                + " states of " + variable.getName();
    }

    private static boolean isANumber(String name) {
        try {
            Double.parseDouble(name);
            return true;
        } catch (NumberFormatException notANumber) {
            return false;
        }
    }

    /**
     * Returns a copy: the covariates name the variables and do not change with the order of the states.
     *
     * @throws NotSupportedOperationException with the reason given by {@link #whyStatesCannotBeReordered}, if any.
     */
    protected Potential copyIfTheStatesCanBeReordered(Variable variable) {
        String why = whyStatesCannotBeReordered(variable);
        if (why != null) {
            throw new NotSupportedOperationException(why);
        }
        return copy();
    }

    /** How the uncertainty matrix given to a constructor is read: as a covariance matrix or as its Cholesky decomposition. */
    public enum MatrixType {
        COVARIANCE, CHOLESKY
    }
}
