package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.List;

/**
 * Potential which represents an increment in the value taken by a numeric variable.
 * TODO It does not represent a probability distribucion --???
 * @author cmyago
 * @version 1.0 10/04/2020 - Adapted from Uniform
 * 04/01/2023 - FIXME merge with CycleLengthShift?
 */
@PotentialType(names = "Increment")
public class IncrementPotential extends Potential implements DESSimulablePotential {
	/**
	 * Number of increments
	 */
	private int incrementedValue=0;

	// Constructors

	public IncrementPotential(List<Variable> variables, PotentialRole role) {
		super(variables, role);

	}


	public IncrementPotential(PotentialRole role, Variable... variables) {
		this(toList(variables), role);
	}

	/**
	 * Copy constructor; the copy's counter starts at 0.
	 */
	public IncrementPotential(IncrementPotential potential) {
		super(potential);
	}

	// Methods

	/**
	 * Returns true if the network is a discrete-event simulation network and the first variable is
	 * numeric.
	 */
	public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
		//10/01/2023 FIXME Provisional; only for DESnets
		return (node.getProbNet().getNetworkType() instanceof DESNetworkType) && (variables.get(0).getVariableType() == VariableType.NUMERIC);
//				&& (variables.stream().filter(v -> v.equals(node.getVariable())).count()==2);//Check this use of equals
	}

	/**
	 * {@inheritDoc}
	 * <p>This potential does not draw a random sample: it increments and returns an
	 * internal counter, so successive calls yield consecutive integer values.</p>
	 */
	@Override
	public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) {
		//14/08/2022 Check; currently value is stored here and in DES record
		return ++incrementedValue;
	}

	/**
	 * {@inheritDoc}
	 * <p>Resets the internal increment counter back to zero.</p>
	 */
    @Override
	public void resetSimulation(){

		incrementedValue =0;
	}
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
	
	
	@Override public Potential copy() {
		return new IncrementPotential(this);
	}

	@Override public boolean isUncertain() {
		return false;
	}

	@Override public String toString() {
		return super.toString() + " = Increment";
	}

	/** Does nothing. */
	@Override public void scalePotential(double scale) {

	}

	@Override public Potential deepCopy(ProbNet copyNet) {
		IncrementPotential potential = (IncrementPotential) super.deepCopy(copyNet);
		return potential;

	}
	/** Reordering is not implemented for this potential; returns {@code null}. */
	@Override
	public Potential reorder(List<Variable> newOrderOfVariables) {
		return null;
	}
	/** Reordering is not implemented for this potential; returns {@code null}. */
	@Override
	public Potential reorder(Variable variable, State[] newOrder) {
		return null;
	}
}
