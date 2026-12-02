/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.expression.ReferencedExpression;
import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.*;
import java.util.stream.Collectors;

/**
 * A set of findings, at most one per variable, kept in a map from each variable to its finding.
 *
 * @author Manuel Arias
 * @author fjdiez
 * @version 1.0
 * @see Finding
 * @since OpenMarkov 1.0
 */
public class EvidenceCase implements ClassLocalizable {
    
    // Attribute
    /**
     * List of findings {@code HashMap} of key={@code Variable} and
     * value={@code Finding}. The constructors that create it keep the findings in the order they were added, so that
     * {@link #getVariables()} and {@link #getFindings()} give the same order in every run.
     */
    protected final HashMap<Variable, Finding> findings;
    
    // Constructors
    
    /**
     * Creates an evidence case that keeps {@code findings} itself, not a copy, as its map of findings.
     */
    public EvidenceCase(HashMap<Variable, Finding> findings) {
        this.findings = findings;
    }
    
    /**
     * Creates an evidence case with these findings, in this order.
     *
     * @throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther if two findings give
     *                                                                      the same variable
     *                                                                      different states
     */
    public EvidenceCase(List<Finding> findings)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        this.findings = new LinkedHashMap<>();
        for (Finding finding : findings) {
            this.addFinding(finding);
        }
    }
    
    public EvidenceCase() {
        findings = new LinkedHashMap<>();
    }
    
    /**
     * Creates a copy of {@code evidenceCase} that shares its finding objects; a {@code null} argument gives an empty
     * evidence case.
     */
    public EvidenceCase(EvidenceCase evidenceCase) {
        this.findings = evidenceCase == null ? new LinkedHashMap<>() : new LinkedHashMap<>(evidenceCase.findings);
    }
    
    // Methods
    
    /**
     * Condition: There is a finding for this variable in the evidence
     *
     * @return The index of the state assigned to the variable.
     */
    public int getState(Variable variable) {
        return getFinding(variable).getStateIndex();
    }
    
    /**
     * Condition: There is a finding for this variable in the evidence
     *
     * @return The value of a evidence for a continuous or hybrid variable; for a finding that has no numerical
     * value, the index of its state.
     */
    public double getNumericalValue(Variable variable) {
        return getFinding(variable).getNumericalValue();
    }
    
    /**
     * Adds {@code finding}, unless there is already a compatible finding for its variable, which is then kept.
     *
     * @throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther if the finding already stored for the
     *                                                                      variable is not compatible with
     *                                                                      {@code finding}, as
     *                                                                      {@link #isCompatible} decides
     */
    public void addFinding(Finding finding) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        if (!isCompatible(finding)) {
            Finding alreadyExistingFinding = findings.get(finding.getVariable());
            throw new IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther(finding, alreadyExistingFinding);
        }
        if (!findings.containsKey(finding.getVariable())) {
            findings.put(finding.getVariable(), finding);
        }
    }
    
    /**
     * Adds {@code finding}, replacing the finding for the same variable if there is one.
     */
    public void changeFinding(Finding finding) {
        // Replaced where it was, so that the finding keeps its place in the order
        findings.put(finding.getVariable(), finding);
    }
    
    /**
     * Adds each of {@code findings} as {@link #addFinding(Finding)} does.
     */
    public void addFindings(Collection<Finding> findings) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        for (Finding finding : findings) {
            addFinding(finding);
        }
    }
    
    /**
     * Adds, as {@link #addFinding(Finding)} does, a finding that puts the variable of {@code probNet} named
     * {@code variableName} in its state named {@code stateName}. The variable must exist in {@code probNet}.
     */
    public void addFinding(ProbNet probNet, String variableName, String stateName) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        Variable variable = probNet.getVariable(variableName);
        int stateIndex = variable.getStateIndex(stateName);
        addFinding(new Finding(variable, stateIndex));
    }
    
    /**
     * Adds, as {@link #addFinding(Finding)} does, a finding that gives the numerical value {@code value} to the
     * variable of {@code probNet} named {@code variableName}. The variable must exist in {@code probNet}.
     */
    public void addFinding(ProbNet probNet, String variableName, double value)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        Variable variable = probNet.getVariable(variableName);
        addFinding(new Finding(variable, value));
    }
    
    /**
     * @return the removed finding, or {@code null} if there was none for {@code variable}
     */
    public @Nullable Finding removeFinding(Variable variable) {
        Finding finding = getFinding(variable);
        if (finding == null) {
            return null;
        }
        return findings.remove(finding.getVariable());
    }
    
    /**
     * Removes the finding for the variable with the given name.
     *
     * @return the removed {@code Finding}, or {@code null} if no finding matched
     */
    public @Nullable Finding removeFinding(String variableName) {
        for (Variable variable : findings.keySet()) {
            if (variable.getName().contentEquals(variableName)) {
                return findings.remove(variable);
            }
        }
        return null;
    }
    
    /**
     * @return The set of variables associated to the set of findings in the
     * same order: {@code ArrayList} of {@code Variable}.
     */
    public List<Variable> getVariables() {
        return new ArrayList<>(findings.keySet());
    }
    
    /**
     * @return the finding for {@code variable}, or {@code null} if there is none
     */
    public Finding getFinding(Variable variable) {
        return findings.get(variable);
    }
    
    /**
     * @return findings: {@code ArrayList} of {@code Finding}s.
     */
    public List<Finding> getFindings() {
        return new ArrayList<>(findings.values());
    }
    
    /**
     * @return the value of each finding as a formula reads it: the number observed for a numeric variable, which
     * has no state, and the name of the state for the others
     */
    public Map<Variable, String> getFindingsMap() {
        return this.findings.entrySet().stream().collect(
                Collectors.toMap(Map.Entry::getKey,
                                 entry -> entry.getKey().getVariableType() == VariableType.NUMERIC
                                         ? ReferencedExpression.toExpression(entry.getValue().getNumericalValue())
                                         : entry.getValue().getState()));
    }
    
    /**
     * Returns true if the evidence case contains a finding for this variable.
     */
    public boolean contains(Variable variable) {
        return findings.containsKey(variable);
    }
    
    /**
     * Checks whether there is a finding for at least one of {@code variables}.
     */
    public boolean existsEvidence(List<Variable> variables) {
        for (Variable variable : variables) {
            if (findings.get(variable) != null) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Returns the nodes of {@code probNet} whose variables have no finding in this evidence case.
     */
    public List<Node> getRemainingNodes(ProbNet probNet) {
        List<Node> probNetNodes = probNet.getNodes();
        List<Node> remainingNodes = new ArrayList<>();
        for (Node node : probNetNodes) {
            if (!contains(node.getVariable())) {
                remainingNodes.add(node);
            }
        }
        return remainingNodes;
    }
    
    /**
     * @return {@code true} if there are no findings. {@code boolean}
     */
    public boolean isEmpty() {
        return findings.isEmpty();
    }
    
    /**
     * Overrides {@code toString} method. Mainly for test purposes. It
     * writes the name of the variables and the findings.
     */
    public String toString() {
        String string = "[";
        Collection<Finding> findingsCollection = findings.values();
        for (Finding finding : findingsCollection) {
            if (string.compareTo("[") != 0) {
                string = string + ", ";
            }
            string = string + finding.toString();
        }
        string = string + "]\n";
        return string;
    }
    
    /**
     * Returns this evidence extended with the findings that the deterministic potentials of
     * {@code probNet} force: if, once every parent is observed, a table leaves a single state with
     * non-zero probability, that state is certain and becomes a finding. Repeated until nothing new
     * is induced.
     *
     * <p>This evidence is left untouched; the extension is returned.
     *
     * @param probNet Network whose deterministic potentials may force new findings
     * @return a new evidence case with this one's findings plus the induced ones
     * @throws IncompatibleEvidenceException.FindingIsNotTheFixedValue if a potential forces on a variable a value
     *                                                                 that is not compatible with its finding
     */
    public EvidenceCase extendedWith(ProbNet probNet) throws IncompatibleEvidenceException.FindingIsNotTheFixedValue {
        EvidenceCase extended = new EvidenceCase(this);
        extended.extendInPlace(probNet);
        return extended;
    }

    private void extendInPlace(ProbNet probNet) throws IncompatibleEvidenceException.FindingIsNotTheFixedValue {
        // No test on the network type. Inducing findings is not a MID-only idea. TablePotential
        // implements getInducedFindings, so a deterministic table in a plain Bayesian network does
        // force a value: if, once every parent is observed, only one state keeps a non-zero
        // probability, that state is certain.
        for (Potential potential : probNet.getPotentials()) {
            List<Finding> newFindings = (List<Finding>) potential.getInducedFindings(this);
            for (Finding newFinding : newFindings) {
                if (!isCompatible(newFinding)) {
                    throw new IncompatibleEvidenceException.FindingIsNotTheFixedValue(
                            findings.get(newFinding.getVariable()), newFinding);
                }
                findings.put(newFinding.getVariable(), newFinding);
            }
        }
        Queue<Finding> pendingFindings = new LinkedList<>(findings.values());
        while (!pendingFindings.isEmpty()) {
            Finding oldFinding = pendingFindings.poll();
            Variable oldVariable = oldFinding.getVariable();
            List<Potential> potentials = probNet.getPotentials(oldVariable);
            for (Potential potential : potentials) {
                List<Finding> newFindings = (List<Finding>) potential.getInducedFindings(this);
                for (Finding newFinding : newFindings) {
                    if (!findings.containsKey(newFinding.getVariable())) {
                        findings.put(newFinding.getVariable(), newFinding);
                        pendingFindings.add(newFinding);
                    }
                }
            }
        }
        
    }
    
    /**
     * Checks that the {@code newFinding} is not inconsistent with the
     * actual evidence.
     *
     * @return {@code true} if there is no finding for the variable of {@code newFinding} or the existing one has the
     * same state (FINITE_STATES), the same numerical value (NUMERIC), or either of them (DISCRETIZED); always
     * {@code true} for an EVENT variable
     */
    public boolean isCompatible(Finding newFinding) {
        Variable variable = newFinding.getVariable();
        Finding existingFinding = findings.get(variable);
        if (existingFinding == null) {
            return true;
        }
        VariableType variableType = variable.getVariableType();
        return switch (variableType) {
            case FINITE_STATES -> newFinding.stateIndex == existingFinding.stateIndex;
            case NUMERIC -> newFinding.numericalValue == existingFinding.numericalValue;
            case DISCRETIZED -> (newFinding.stateIndex == existingFinding.stateIndex) || (
                    newFinding.numericalValue == existingFinding.numericalValue
            );
            case EVENT -> true;
        };
    }
    
    /**
     * Creates a new evidence case with all temporal findings shifted backwards
     * by the given time difference. A temporal finding whose shifted variable is not in {@code probNet} is left
     * out. Non-temporal findings are copied as-is.
     *
     * @param timeDifference the number of time slices to shift backwards
     * @param probNet        the network used to resolve shifted variables
     * @return a new {@code EvidenceCase} with shifted findings
     */
    public EvidenceCase shiftEvidenceBackwards(int timeDifference, ProbNet probNet) {
        try {
            EvidenceCase shiftedEvidence = new EvidenceCase();
            for (Finding finding : findings.values()) {
                Variable findingVariable = finding.getVariable();
                // generate shifted finding
                if (findingVariable.isTemporal()) {
                    if (probNet.containsShiftedVariable(findingVariable, -timeDifference)) {
                        Variable shiftedVariable = probNet.getShiftedVariable(findingVariable, -timeDifference);
                        Finding shiftedFinding = new Finding(shiftedVariable, finding.stateIndex);
                        shiftedFinding.numericalValue = finding.numericalValue;
                        shiftedEvidence.addFinding(shiftedFinding);
                    }
                } else {
                    // add non-temporal findings
                    shiftedEvidence.addFinding(finding);
                }
            }
            return shiftedEvidence;
        } catch (IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther e) {
            // Unreachable code
            throw new UnreachableException("shifted finding: ", e);
        }
    }
    
    /**
     * @return The number of findings in the evidence case
     */
    public int getNumberOfFindings() {
        if (findings == null) {
            return 0;
        }
        return findings.size();
    }
    
    /**
     * Adds to this evidence case the findings of {@code evidenceCaseToFuse}; a {@code null} argument does nothing.
     *
     * @param evidenceCaseToFuse Evidence case to fuse
     * @param overwrite          if true the findings in the parameter will overwrite those in
     *                           this EvidenceCase
     */
    public void fuse(EvidenceCase evidenceCaseToFuse, boolean overwrite) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        if (evidenceCaseToFuse == null) {
            return;
        }
        for (Finding finding : evidenceCaseToFuse.getFindings()) {
            if (this.contains(finding.getVariable())) {
                if (overwrite) {
                    changeFinding(finding);
                }
            } else {
                this.addFinding(finding);
            }
        }
    }
    
}