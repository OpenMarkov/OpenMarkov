package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Potential that computes TTE from a piecewise exponential distribution.
 * Life tables are also sampled as piecewise exponential distributions.
 *
 * It is define complete piecewise distribution but considering that when computing its time-to-event it starts at a certain value.
 * For example, the table contains a full Life Table but each patient enter the model at a certain age
 *
 * Probabilities may be in probability of a time unit format or in rate format.
 *
 * The starting value is defined by initTimeFunction.
 *
 * The table is organised in the following format:
 * time_0, probabilityPerTimeUnit in the interval [time_0, time_1)
 * time_1, probabilityPerTimeUnit  in the interval [time_1, time_2)
 * ...
 * time_i, probabilityPerTimeUnit  in the interval [time_i, time_i+1)
 * ...
 * time_n, probabilityPerTimeUnit  in the interval [time_n, infinite)
 *
 * The cycle units are the same of the rest of the model and are those in which the discount is expressed.
 * time_0 &lt; time_1 &lt; ... &lt; time_i &lt; ... &lt; time_n
 *
 * When time_0 = 0, time unit is year, and every time_i+1 - time_i = 1 we have the traditional life table
 *
 * FIXME The table can be introduced in the GUI graph or read from a file ??
 * @author cmyago
 * @version 1.0
 *
 */
public class PiecewiseExponentialPotential extends Potential implements DESSimulablePotential {
	private final List<Variable> numericVariables;
//	/**
//	 * True if the initial value is the first interval
//	 */
//	private boolean useFirstInterval= true;
	/**
	 * True if the distribution is defined by rates instead of unit of time probabilities (such as annual probability, monthly probability)
	 */
	private boolean useRates;
	/**
	 * Piecewise table; intervals; probabilities
	 * {@code <time_i, prob_i>}
	 */
	private TreeMap<Double, Double> piecewiseTable= new TreeMap<>();

	/**
	 * a_i = (1-p_i)^(t_i+1-t_i), or e^(-rate_i*(t_i+1-t_i)) with rates
	 * Product(a_i) = a_0*a_1*...*a_i
	 * {@code <t_i, a_i-1*...*a_0>}
	 */
	private TreeMap<Double, Double> aProduct;

	/**
	 * {@code < a_i*a_i-1*...*a_0, t_i>}; the last time, t_n, has the key 0
	 */
	private TreeMap<Double,Double> inverseAProduct;

//	/**
//	 * Represent the product needed for computing the survival function in the interval [time_i, time_i+1)
//	 * TreeMap with pairs <time_i,
//	 * (1-prob_i-1)^(time_i - time_i-1)*...*(1-prob_0)^(time_1 - time_0),
//	 *
//	 */
//	 private final TreeMap<Double, Double> survivalProduct = new TreeMap<>();

	/**
	 * Formula on the parents that gives the time in the table from which the time to event is
	 * counted (for example, the age at which a patient enters the model)
	 */
	private FunctionPotential initTimeFunction;




//	public PiecewiseExponentialPotential(List<Variable> variables, PotentialRole role, TreeMap piecewiseTable) {
//		this(variables,role);
//		setPiecewiseTable(piecewiseTable);
//
//	}


	/**
	 * Creates a potential given by probabilities, not rates, whose table holds a probability 1 from
	 * time 0 and whose starting time is 0.
	 */
	public PiecewiseExponentialPotential(List<Variable> variables, PotentialRole role) {
		super(variables, role);
		this.numericVariables =  variables.subList(1,variables.size()).stream().
				filter(variable -> (variable.getVariableType() == VariableType.NUMERIC)
						|| (variable.getVariableType() == VariableType.EVENT)).collect(Collectors.toList());
		useRates = false;
		piecewiseTable.put(0.0,1.0);
		setPiecewiseTable(piecewiseTable);
		this.initTimeFunction = new FunctionPotential(variables, role, new VariableExpression(variables, piecewiseTable.firstKey().toString()));
	}

	/**
	 * @param piecewiseTable   starting time of each interval and its probability per unit of time or,
	 *                         if {@code useRates}, its rate; the map is kept, not copied
	 * @param initTimeFunction formula that gives the time from which the time to event is counted
	 * @throws InvalidArgumentException if a value of the table is out of range as a rate or as a probability
	 */
	public PiecewiseExponentialPotential(List<Variable> variables, PotentialRole role, TreeMap piecewiseTable, FunctionPotential initTimeFunction, boolean useRates) {
		this(variables,role);
		// Before the table: its values are checked, and the survival computed, as rates or as probabilities
		this.useRates = useRates;
		setPiecewiseTable(piecewiseTable);
		this.initTimeFunction = initTimeFunction;
	}



	public PiecewiseExponentialPotential(PotentialRole role, Variable... variables) {
		this(toList(variables), role);
	}

	public PiecewiseExponentialPotential(PiecewiseExponentialPotential potential) {
		// The table and the function are copied
		this(potential.getVariables(),potential.getPotentialRole(),
				new TreeMap<>(potential.getPiecewiseTable()),
				(FunctionPotential) potential.initTimeFunction.copy(),
				potential.useRates);
		copyAttributesFrom(potential);
	}

	// Methods
	/**
	 * Sets the table, which is kept, not copied, and computes the survival products from it.
	 *
	 * @throws InvalidArgumentException if a value of the table is out of range as a rate or as a
	 *         probability; the potential is left as it was
	 */
	public void setPiecewiseTable(TreeMap<Double, Double> piecewiseTable) {
		// A value out of range would give times that are not numbers, or negative
		for (double value : piecewiseTable.values()) {
			if (!isValidValue(value, useRates)) {
				throw useRates
				      ? new InvalidArgumentException(value, "rate", "must be a finite number not below 0")
				      : new InvalidArgumentException(value, "probability", "must be a number between 0 and 1");
			}
		}
		this.piecewiseTable = piecewiseTable;
		aProduct = new TreeMap<>();
		inverseAProduct = new TreeMap<>();
		List<Double> timeI = new ArrayList<>(piecewiseTable.keySet());
		List<Double> probI = new ArrayList<>(piecewiseTable.values());
		double a =1;
		for (int i = 0; i < timeI.size(); i++) {
			aProduct.put(timeI.get(i),a);
			if (i<timeI.size() -1) {
				a *= survival(probI.get(i), timeI.get(i + 1) - timeI.get(i));
			} else {
				a = 0;
			}
			inverseAProduct.put(a, timeI.get(i));
		}

	}

	/**
	 * Whether {@code value} can be in the table: a probability per unit of time between 0 and 1 or, if
	 * {@code useRates}, a rate that is a finite number not below 0.
	 */
	public static boolean isValidValue(double value, boolean useRates) {
		// Written so that NaN does not pass either
		return useRates ? value >= 0 && value < Double.POSITIVE_INFINITY : value >= 0 && value <= 1;
	}

	/**
	 * The probability that the event does not happen during {@code duration} in a stretch whose value is
	 * {@code value}. The only computation, with {@link #logSurvivalPerUnitOfTime}, where rates and probabilities differ.
	 */
	private double survival(double value, double duration) {
		return useRates ? Math.exp(-value * duration) : Math.pow(1 - value, duration);
	}

	/** The logarithm of {@link #survival} during one unit of time. */
	private double logSurvivalPerUnitOfTime(double value) {
		return useRates ? -value : Math.log(1 - value);
	}
	/**
	 * Returns true if the network is a discrete-event simulation network and either the node is an
	 * event node or the first of {@code variables} is numeric.
	 */
	public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
		return (node.getProbNet().getNetworkType() instanceof DESNetworkType) &&
				((node.getNodeType() == NodeType.EVENT)
				|| (variables.get(0).getVariableType()==VariableType.NUMERIC));
	}

	/**
	 * Returns the number of random numbers needed to draw a sample, which equals the number
	 * of intervals (entries) in the piecewise table.
	 *
	 * @return the size of the piecewise table
	 */
	@Override
	public int numRandomNumbersNeeded(){
		return piecewiseTable.size();
	}

	/**
	 * {@inheritDoc}
	 * <p>
	 * Draws a time-to-event from the piecewise exponential distribution by inverse-CDF sampling,
	 * conditioned on the entry time computed by {@link #getInitTimeFunction()}. The returned value
	 * is the sampled time relative to that entry time (i.e. {@code sample - initValue}), or
	 * {@code Double.POSITIVE_INFINITY} if the event never happens.
	 *
	 * @throws InvalidArgumentException if the entry time is lower than
	 *         the first time in the piecewise table
	 */
	@Override
	public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws OpenMarkovException {
		//initValue should be >= than time_0
		double initValue = initTimeFunction.sampleConditionedVariable(new double[]{0},parents);
		if (initValue < piecewiseTable.firstKey()){
			throw new InvalidArgumentException("Piecewise Exponential: initValue lower than first value in timetable");
		}

		//Get survival value of initValue; floorEntry has complexity O(log(n))
		double initValueFloor = piecewiseTable.floorEntry(initValue).getKey().doubleValue(); //time_i
		double initValueProb = piecewiseTable.floorEntry(initValue).getValue().doubleValue(); //p_i
 		double initValueProduct = aProduct.floorEntry(initValue).getValue().doubleValue() ; //a_i
		double initValueSurv = survival(initValueProb, initValue - initValueFloor)*initValueProduct;
		//Get conditioned random number:
		double u =randomNumbers[0]*initValueSurv;

		// A drawn 0 means the survival never falls that low: the event does not happen in any
		// representable time. The formula below would answer NaN.
		if (u <= 0) {
			return Double.POSITIVE_INFINITY;
		}

		//Get the quantile interval
		double tI = inverseAProduct.get(inverseAProduct.floorKey(u));
		double prodAi = aProduct.get(tI);
		double pI = piecewiseTable.get(tI);
		// During a stretch with probability 0 the survival is flat, so u can only be its exact
		// level and the inverse distribution jumps to the first later time where the risk resumes;
		// the formula below would divide 0 by 0 there.
		while (pI == 0) {
			Double timeWhereRiskResumes = piecewiseTable.higherKey(tI);
			if (timeWhereRiskResumes == null) {
				return Double.POSITIVE_INFINITY;
			}
			tI = timeWhereRiskResumes;
			prodAi = aProduct.get(tI);
			pI = piecewiseTable.get(tI);
		}
		double sample = tI + (Math.log(u) - Math.log(prodAi))/logSurvivalPerUnitOfTime(pI);
		return sample - initValue;


	}


//    @Override
//	public void resetSimulation(){
//
//		incrementedValue =0;
//	}
	// Methods
	@Override
	public @NotNull TablePotential tableProject(
			EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials)
			throws NonProjectablePotentialException {
		//TODO
		throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
	}
	
	@Override public Potential project(EvidenceCase evidenceCase) throws NonProjectablePotentialException {
		throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
	}
	
	
	/** {@inheritDoc} The list of numeric parents and the function that gives the initial time follow. */
	@Override public void replaceVariable(int position, Variable variable) {
		Variable oldVariable = variables.get(position);
		super.replaceVariable(position, variable);
		numericVariables.replaceAll(numeric -> numeric == oldVariable ? variable : numeric);
		initTimeFunction.replaceVariable(oldVariable, variable);
	}

	@Override public Potential copy() {
		return new PiecewiseExponentialPotential(this);
	}

	/** {@inheritDoc} The table and the formula of the starting time are kept; a link from the node to itself is a parent too. */
	@Override public Potential addVariable(Variable variable) {
		if (variables.subList(1, variables.size()).contains(variable)) {
			return super.addVariable(variable);
		}
		List<Variable> newVariables = new ArrayList<>(variables);
		newVariables.add(variable);
		return withVariables(newVariables, initTimeFunction.getFunction().asStringExpression());
	}

	@Override public boolean keepsItsValuesWithALinkToItself() {
		return true;
	}

	/**
	 * {@inheritDoc} The table is kept, and so is the formula of the starting time unless it uses the parent: then the
	 * starting time is the first time of the table.
	 */
	@Override public Potential removeVariable(Variable variable) {
		int parent = variables.lastIndexOf(variable);
		if (parent < 1) {
			return super.removeVariable(variable);
		}
		List<Variable> newVariables = new ArrayList<>(variables);
		newVariables.remove(parent);
		VariableExpression formula = initTimeFunction.getFunction();
		return withVariables(newVariables, formula.references().contains(variable)
		                                   ? piecewiseTable.firstKey().toString() : formula.asStringExpression());
	}

	/** This potential on {@code newVariables}, with {@code initialTime} as the formula of the starting time. */
	private PiecewiseExponentialPotential withVariables(List<Variable> newVariables, String initialTime) {
		FunctionPotential initialTimeFunction = new FunctionPotential(newVariables, role,
		                                                              new VariableExpression(newVariables, initialTime));
		PiecewiseExponentialPotential result = new PiecewiseExponentialPotential(
				newVariables, role, new TreeMap<>(piecewiseTable), initialTimeFunction, useRates);
		result.copyAttributesFrom(this);
		return result;
	}

	@Override public boolean isUncertain() {
		return false;
	}

	@Override public String toString() {
		return super.toString() + " = Piecewise exponential";
	}

	/** Does nothing. */
	@Override public void scalePotential(double scale) {

	}

	@Override public Potential deepCopy(ProbNet copyNet) {
		PiecewiseExponentialPotential potential = (PiecewiseExponentialPotential) super.deepCopy(copyNet);
		potential.numericVariables.replaceAll(numeric -> potential.variables.get(variables.indexOf(numeric)));
		potential.initTimeFunction = (FunctionPotential) initTimeFunction.deepCopy(copyNet);
		return potential;
	}

	/** The reason of the formula of the starting time, which may use the position of a state as its value. */
	@Override public @Nullable String whyStatesCannotBeReordered(Variable variable) {
		return initTimeFunction.whyStatesCannotBeReordered(variable);
	}

	/** Reordering is not supported for this potential; always returns {@code null}. */
	@Override
	public Potential reorder(List<Variable> newOrderOfVariables) {
		return null;
	}
	/** Returns a copy, unless {@link #whyStatesCannotBeReordered} gives a reason. */
	@Override
	public Potential reorder(Variable variable, State[] newOrder) {
		String why = whyStatesCannotBeReordered(variable);
		if (why != null) {
			throw new NotSupportedOperationException(why);
		}
		return copy();
	}

	/** Does not depend on the states of its parents: returns a copy. */
	@Override
	public Potential withTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
		return copy();
	}


	/** Returns the parents that are numeric or events. */
	public List<Variable> getNumericVariables() {
		return numericVariables;	}

	/**
	 * TreeMap with pairs {@code <lower_bound_interval, probability_per_time_unit>}, or
	 * {@code <lower_bound_interval, rate>} if {@link #isUseRates()}
	 */
	public TreeMap<Double, Double> getPiecewiseTable() {
		return piecewiseTable;
	}


	public FunctionPotential getInitTimeFunction() {
		return initTimeFunction;
	}

	public void setInitTimeFunction(FunctionPotential initTimeFunction) {
		this.initTimeFunction = initTimeFunction;
	}

	/**
	 * True if the distribution is defined by rates instead of unit of time probabilities (such as annual probability, monthly probability)
	 */
	public boolean isUseRates() {
		return useRates;
	}

	/**
	 * @throws InvalidArgumentException if a value of the table is out of range as a rate or as a probability; the
	 *         relation is left as it was
	 */
	public void setUseRates(boolean useRates) {
		boolean before = this.useRates;
		this.useRates = useRates;
		try {
			// The values are checked again, and the survival computed again, as what they now are
			setPiecewiseTable(piecewiseTable);
		} catch (InvalidArgumentException valueOutOfRange) {
			this.useRates = before;
			throw valueOutOfRange;
		}
	}


}
