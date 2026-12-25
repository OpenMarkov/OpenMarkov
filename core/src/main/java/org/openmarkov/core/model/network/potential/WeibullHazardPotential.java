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
import org.openmarkov.core.exception.ThereIsNoTimeVariableInWeibullHazardPotential;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Weibull hazard potential for survival analysis. Models the probability of a binary
 * event (e.g., death/survival) as a function of time using the Weibull hazard function,
 * parameterized by a shape parameter (gamma) and covariates. Used in cost-effectiveness
 * and temporal Bayesian network models.
 */
public class WeibullHazardPotential extends GLMPotential implements DESSimulablePotential {
    
    protected static final VariableExpression[] MANDATORY_COVARIATES = new VariableExpression[]{
            VariableExpression.Common.GAMMA,
            VariableExpression.Common.CONSTANT
    };
    
    /**
     * Whether the coefficients give the logarithm of the rate
     */
    protected boolean log = true;
    
    /**
     * Time variable
     */
    private Variable timeVariable = null;
    
    public WeibullHazardPotential(List<Variable> variables, PotentialRole role, VariableExpression[] covariates,
                                  double[] coefficients) {
        super(variables, role, covariates, coefficients);
    }
    
    public WeibullHazardPotential(List<Variable> variables, PotentialRole role, VariableExpression[] covariates,
                                  double[] coefficients, double[] covarianceMatrix) {
        super(variables, role, covariates, coefficients, covarianceMatrix);
    }
    
    public WeibullHazardPotential(List<Variable> variables, PotentialRole role, double[] coefficients,
                                  double[] covarianceMatrix) {
        super(variables, role, getDefaultCovariates(variables, role, MANDATORY_COVARIATES), coefficients,
              covarianceMatrix);
    }
    
    public WeibullHazardPotential(List<Variable> variables, PotentialRole role, VariableExpression[] covariates,
                                  double[] coefficients, double[] uncertaintyMatrix, MatrixType matrixType) {
        super(variables, role, covariates, coefficients, uncertaintyMatrix, matrixType);
    }
    
    public WeibullHazardPotential(List<Variable> variables, PotentialRole role, double[] coefficients,
                                  double[] uncertaintyMatrix, MatrixType matrixType) {
        super(variables, role, getDefaultCovariates(variables, role, MANDATORY_COVARIATES), coefficients,
              uncertaintyMatrix, matrixType);
    }
    
    public WeibullHazardPotential(List<Variable> variables, PotentialRole role) {
        this(variables, role, getDefaultCovariates(variables, role, MANDATORY_COVARIATES),
             new double[variables.size() + 1]);
    }
    
    public WeibullHazardPotential(WeibullHazardPotential potential) {
        super(potential);
        timeVariable = potential.timeVariable;
        log = potential.log;
    }
    
    /**
     * Returns whether the first variable is temporal, finite-states and with two states, or the network
     * of {@code node} is a discrete-event simulation network.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        return !variables.isEmpty() && variables.get(0).isTemporal()
                && variables.get(0).getVariableType() == VariableType.FINITE_STATES
                && variables.get(0).getNumStates() == 2
                // 21/11/2023 - for DESnets vs MIDs; FIXME currently only checks it is a DESnet
                || node.getProbNet().getNetworkType() instanceof DESNetworkType;
    }
    
    /**
     * Projecting to a generic {@link Potential} is not supported; use the
     * {@code tableProject} methods instead.
     *
     * @throws NotSupportedOperationException always
     */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    @Override public VariableExpression[] getMandatoryCovariatesOfThisPotential() {
        return MANDATORY_COVARIATES;
    }

    /**
     * Returns the coefficient of gamma, which is the logarithm of the shape parameter.
     */
    public double getGamma() {
        return coefficients[indexOfMandatory(VariableExpression.Common.GAMMA)];
    }
    
    /**
     * Sets the coefficient of gamma, which is the logarithm of the shape parameter.
     */
    public void setGamma(double gamma) {
        this.coefficients[indexOfMandatory(VariableExpression.Common.GAMMA)] = gamma;
    }
    
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                double[] coefficients, VariableExpression[] covariates, List<Variable> evidencelessVariables,
                                                Map<Variable, String> variableValues) throws NonProjectablePotentialException.MissingEvidenceInVariable, NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable, NonProjectablePotentialException.HazardRateIsNegative, NonProjectablePotentialException.HazardIsNotAProbability {
        Variable conditionedVariable = getConditionedVariable();
        
        int gammaIndex = getGammaIndex(covariates);
        int constantIndex = getConstantIndex(covariates);
        
        evidencelessVariables.remove(timeVariable);
        
        int numConfigurations = 1;
        for (Variable evidencelessVariable : evidencelessVariables) {
            numConfigurations *= evidencelessVariable.getNumStates();
        }
        
        List<Variable> projectedPotentialVariables = new ArrayList<>(evidencelessVariables);
        projectedPotentialVariables.add(0, variables.get(0));
        if (timeVariable != null && timeVariable.getVariableType() != VariableType.NUMERIC && !evidenceCase
                .contains(timeVariable)) {
            projectedPotentialVariables.add(timeVariable);
        }
        TablePotential projectedPotential = new TablePotential(projectedPotentialVariables, role);
        int[] dimensions = projectedPotential.getDimensions();
        int[] offsets = projectedPotential.getOffsets();
        
        double[] ts;
        if (timeVariable != null && timeVariable.getVariableType() != VariableType.NUMERIC) {
            ts = new double[timeVariable.getNumStates()];
            double timeDifference = conditionedVariable.getTimeSlice() - timeVariable.getTimeSlice();
            for (int i = 0; i < ts.length; ++i) {
                ts[i] = Double.parseDouble(timeVariable.getStates()[i].getName()) + timeDifference;
            }
        } else {
            ts = new double[1];
            double t = (conditionedVariable.getTimeSlice() >= 0) ? conditionedVariable.getTimeSlice() : 1;
            if (timeVariable != null) {
                if (!evidenceCase.contains(timeVariable)) {
                    throw new NonProjectablePotentialException.MissingEvidenceInVariable(this, timeVariable);
                }
                double timeDifference = conditionedVariable.getTimeSlice() - timeVariable.getTimeSlice();
                t = evidenceCase.getFinding(timeVariable).getNumericalValue() + timeDifference;
            }
            ts[0] = t;
        }
        double shape = Math.exp(coefficients[gammaIndex]);
        for (int timeVariableState = 0; timeVariableState < ts.length; ++timeVariableState) {
            double t = ts[timeVariableState];
            for (int i = 0; i < numConfigurations; i++) {
                int configBaseIndex = (i + timeVariableState * numConfigurations) * 2;
                // Set the values of variables without evidence
                for (int j = 1; j < projectedPotentialVariables.size(); ++j) {
                    int index = (configBaseIndex / offsets[j]) % dimensions[j];
                    Variable variable = projectedPotentialVariables.get(j);
                    State[] states = variable.getStates();
                    double value = index;
                    try {
                        value = Double.parseDouble(states[index].getName());
                    } catch (NumberFormatException e) {
                        // ignore
                    }
                    variableValues.put(variable, ReferencedExpression.toExpression(value));
                }
                double lambda = coefficients[constantIndex];
                for (int j = 0; j < coefficients.length; ++j) {
                    if (j != gammaIndex && j != constantIndex) {
                        double covariateValue = Double.parseDouble(covariates[j].evaluateWith(variableValues));
                        lambda += covariateValue * coefficients[j];
                    }
                }
                if (log) {
                    lambda = Math.exp(lambda);
                }
                if (lambda < 0) {
                    throw new NonProjectablePotentialException.HazardRateIsNegative(
                            conditionedVariable, whereIn(variableValues), ReferencedExpression.toExpression(lambda));
                }
                double probability = 0;
                if (t > 0) {
                    // The cycle that ends at t does not start before 0
                    double diff = Math.pow(Math.max(t - 1, 0), shape) - Math.pow(t, shape);
                    probability = 1 - Math.exp(lambda * diff);
                }
                if (!(probability >= 0 && probability <= 1)) {
                    throw new NonProjectablePotentialException.HazardIsNotAProbability(
                            conditionedVariable, whereIn(variableValues), ReferencedExpression.toExpression(t),
                            String.valueOf(probability));
                }
                // p
                projectedPotential.getValues()[configBaseIndex + 1] = probability;
                // Complement (1-p)
                projectedPotential.getValues()[configBaseIndex] = 1 - probability;
            }
        }
        
        return projectedPotential;
    }

    /** @return the values of the parents other than the time variable, such as "with Age = 65 and Sex = Male, " */
    private String whereIn(Map<Variable, String> variableValues) {
        List<String> parents = new ArrayList<>();
        for (Variable parent : variables.subList(1, variables.size())) {
            if (parent != timeVariable && variableValues.containsKey(parent)) {
                parents.add(parent.getName() + " = " + shownValue(parent, variableValues.get(parent)));
            }
        }
        if (parents.isEmpty()) {
            return "";
        }
        String last = parents.removeLast();
        return "with " + (parents.isEmpty() ? last : String.join(", ", parents) + " and " + last) + ", ";
    }

    /** @return the state whose number, its name or else its position, is {@code value}; or {@code value} if none is */
    private static String shownValue(Variable parent, String value) {
        if (parent.getVariableType() == VariableType.FINITE_STATES) {
            State[] states = parent.getStates();
            for (int i = 0; i < states.length; i++) {
                double stateValue = i;
                try {
                    stateValue = Double.parseDouble(states[i].getName());
                } catch (NumberFormatException e) {
                    // the position, as in tableProject
                }
                if (ReferencedExpression.toExpression(stateValue).equals(value)) {
                    return states[i].getName();
                }
            }
        }
        return value;
    }
    
    // It also samples if failure occurs in the present cycle for comparing with MIDs
    //FIXME Consider using this potential for DESnets in general


//	@Override
//	public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) {
//
//		if (timeVariable == null) throw new RuntimeException("Weibull Hazard potential has no time variable; hazard cannot be computed");
//		//I always consider: first coefficient is lngamma; second is constant
//		//lambda = exp(constant + cov1*value_variable_1; cov2*value_variable_2 + covN*value_variable_N)
//		//Efficience problem--> getting findings .Are parents always in the same order through the simulations?
//		//parents.getFindings
//		String[] covariates = getCovariates();
//		double[] coefficients =getCoefficients();
//		//gamma in potential dialos  is lngamma stored in coefficients[0]
//		double gamma =Math.exp(coefficients[0]);
//		//lambda = exp(constant + cov1*value_variable_1; cov2*value_variable_2 + covN*value_variable_N_-1)
//		//last coefficient is the timeVariable; mandatory for sampling due to it is neccesary for lambda
//		double lnlambda = coefficients[1];
//		for (int i = 2; i < coefficients.length ; i++) {
//			int finalI = i;
//			Variable covariateVariable =  variables.stream().filter(variable -> variable.getName().equals(covariates[finalI])).findFirst().orElseThrow(RuntimeException::new);
//			Finding finding = parents.getFinding(covariateVariable);
//			if (covariateVariable.getVariableType().equals(VariableType.FINITE_STATES)){
//				double value = coefficients[i] * finding.getStateIndex();
//				lnlambda += value;
//			} else {
//				double value =coefficients[i] * finding.getNumericalValue();
//				lnlambda +=  value;
//			}
//
//		}
//		double timeVariableValue = parents.getFinding(timeVariable).getNumericalValue();
//		double lambda = Math.exp(lnlambda);
//		//hazard; for one year cycle; FIXME has to be revised
//		double transitionProbability = 1 - Math.exp(lambda*(Math.pow(timeVariableValue,gamma)-Math.pow(timeVariableValue-1,gamma) ));
//		if (randomNumbers[0]<= transitionProbability)
//			return 0;
//		else
//			return 1;
//	}
    
    /**
     * {@inheritDoc}
     * <p>
     * Samples the binary conditioned variable for a single cycle: it computes the one-cycle Weibull
     * transition probability from the shape parameter, the lambda finding and the time finding, and
     * returns the index {@code 1} if the event occurs in this cycle or {@code 0} otherwise.
     *
     * @throws ThereIsNoTimeVariableInWeibullHazardPotential if this potential has no time variable, as the
     *                                                      hazard cannot be computed
     * @throws InvalidArgumentException if no covariate is gamma, or there is no parent named Lambda or no
     *                                  finding for it
     */
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents)
            throws ThereIsNoTimeVariableInWeibullHazardPotential, NonProjectablePotentialException.HazardLambdaIsNegative,
                   NonProjectablePotentialException.HazardIsNotAProbability {
        if (timeVariable == null) {
            throw new ThereIsNoTimeVariableInWeibullHazardPotential(this);
        }
        double[] coefficients = coefficientsInUse();
        // The shape parameter is stored as its logarithm, in the position the covariates declare
        // for gamma; the rest of the class (getGamma, tableProject) reads it the same way.
        int gammaIndex = getGammaIndex(covariates);
        if (gammaIndex == -1) {
            throw new InvalidArgumentException("covariates", "no covariate declares the shape parameter gamma");
        }
        double gamma = Math.exp(coefficients[gammaIndex]);
        // Sampling takes the scale parameter from a parent variable named Lambda, by convention.
        Variable variableLambda = variables.stream().filter(variable -> "Lambda".equals(variable.getName())).findFirst()
                                           .orElseThrow(() -> new InvalidArgumentException("Lambda",
                                                                                           "sampling a Weibull hazard takes the scale parameter from a parent variable named Lambda, and this potential has none"));
        Finding lambdaFinding = parents.getFinding(variableLambda);
        if (lambdaFinding == null) {
            throw new InvalidArgumentException("Lambda", "the evidence carries no value for the variable Lambda");
        }
        double lambda = lambdaFinding.getNumericalValue();
        if (lambda < 0) {
            throw new NonProjectablePotentialException.HazardLambdaIsNegative(
                    getConditionedVariable(), ReferencedExpression.toExpression(lambda));
        }
        double timeVariableValue = parents.getFinding(timeVariable).getNumericalValue();
        //hazard; for one year cycle; FIXME has to be revised
        double transitionProbability = 0;
        if (timeVariableValue > 0) {
            // The cycle that ends at the time does not start before 0
            transitionProbability = 1 - Math.exp(lambda * (Math.pow(Math.max(timeVariableValue - 1, 0), gamma)
                                                           - Math.pow(timeVariableValue, gamma)));
        }
        if (!(transitionProbability >= 0 && transitionProbability <= 1)) {
            throw new NonProjectablePotentialException.HazardIsNotAProbability(
                    getConditionedVariable(), "", ReferencedExpression.toExpression(timeVariableValue),
                    String.valueOf(transitionProbability));
        }
//		System.out.println("Weibull Hazard: timeVariableValue "+ timeVariableValue +" transitionProbability "+ transitionProbability + " randomNumber " + randomNumbers[0]);
        if (randomNumbers[0] < transitionProbability) {
//			System.out.println("Weibull Hazard: state corresponding to 1: " + variables.get(0).getStateName(1));
            return 1;
            
        } else
            return 0;
    }
    
    @Override public Potential copy() {
        return new WeibullHazardPotential(this);
    }
    
    public Variable getTimeVariable() {
        return timeVariable;
    }
    
    public void setTimeVariable(Variable timeVariable) {
        this.timeVariable = timeVariable;
    }
    
    @Override public String toString() {
        return super.toString() + " = Hazard (Weibull)";
    }
    
    @Override public void shift(ProbNet probNet, int timeDifference) {
        super.shift(probNet, timeDifference);
        if (timeVariable != null) {
            timeVariable = probNet.getShiftedVariable(timeVariable, timeDifference);
        }
    }
    
    /**
     * Replaces a variable of the relation and, if it is the time variable, the one kept apart too.
     */
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        if (oldVariable.equals(timeVariable)) {
            timeVariable = variable;
        }
    }
    
    @Override
    protected TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, double[] coefficients, String[] covariates, List<Variable> evidencelessVariables, Map<String, String> variableValues) throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override public void replaceNumericVariable(Variable convertedParentVariable) {
        super.replaceNumericVariable(convertedParentVariable);
        if (timeVariable != null && convertedParentVariable.getName().equals(timeVariable.getName())) {
            setTimeVariable(convertedParentVariable);
        }
    }
    
    /**
     * Returns the position of gamma in {@code covariates}, or -1 if it is not there.
     */
    protected static int getGammaIndex(VariableExpression[] covariates) {
        int gammaIndex = -1;
        int i = 0;
        while (i < covariates.length && gammaIndex == -1) {
            if (covariates[i].asStringExpression().equals(VariableExpression.Common.GAMMA.asStringExpression())) {
                gammaIndex = i;
            }
            ++i;
        }
        return gammaIndex;
    }
    
    public boolean isLog() {
        return log;
    }
    
    public void setLog(boolean log) {
        this.log = log;
    }
    
    @Override public void scalePotential(double scale) {
        throw new NotSupportedOperationException();
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        WeibullHazardPotential potential = (WeibullHazardPotential) super.deepCopy(copyNet);
        
        potential.setLog(this.log);
        
        if (timeVariable != null) {
            potential.setTimeVariable(findVariableToCopy(copyNet, this.timeVariable,
                    () -> "the time variable of the WeibullHazardPotential over " + this.variables));
        }
        
        return potential;
    }
    
    /** Expression-based potential; variable-name-based, not index-based; returns a copy. */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return copy();
    }
    
    /**
     * The conditioned variable has a reason: the probability of the event goes to its second state. A parent has a
     * reason when one of its states is not named with a number: its value is then its position.
     */
    @Override public @Nullable String whyStatesCannotBeReordered(Variable variable) {
        if (variable != getConditionedVariable()) {
            return whyTheStatesOfAParentCannotBeReordered(variable);
        }
        return "the states of " + variable.getName() + " cannot be put in another order while it has a relation of"
                + " type " + PotentialUtils.getPotentialName(getClass()) + ", because that relation gives the"
                + " probability of the event to the second state of " + variable.getName() + ", so its meaning"
                + " depends on the order of its states";
    }

    /** Returns a copy, unless {@link #whyStatesCannotBeReordered} gives a reason. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        return copyIfTheStatesCanBeReordered(variable);
    }
}
