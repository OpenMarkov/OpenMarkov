/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NotSupportedOperationException;

import java.util.Random;

/**
 * One component of a Dirichlet-distributed family. Holds a single
 * {@code alpha} concentration parameter; sampling is performed through an
 * auxiliary {@link GammaFunction}, leaving the normalisation step to
 * {@link DirichletFamily}.
 */
@ProbDensFunctionType(name = "Dirichlet", isValidForNumeric = false, parameters = "alpha")
public class DirichletFunction extends ProbDensFunction {
    private double alpha;
    
    private GammaFunction gammaForSampling;
    
    public DirichletFunction() {
        this.alpha = 0;
        initializePdfForSampling();
    }
    
    public DirichletFunction(double alpha) {
        this.alpha = alpha;
        initializePdfForSampling();
    }
    
    public DirichletFunction(DirichletFunction dirichletFunction) {
        super();
        this.alpha = dirichletFunction.alpha;
        if (dirichletFunction.gammaForSampling != null) {
            this.gammaForSampling = (GammaFunction) dirichletFunction.gammaForSampling.copy();
        }
    }
    
    @Override public void verifyParametersDomain(boolean isChanceVariable) {
        if (alpha <= 0) {
            throw new InvalidArgumentException(alpha, "alpha", "should be a number bigger than 0");
        }
    }
    
    @Override public double[] getParameters() {
        double[] a = new double[1];
        a[0] = alpha;
        return a;
    }
    
    @Override public void setParameters(double[] params) {
        alpha = params[0];
        initializePdfForSampling();
    }
    
    @Override public double getMaximum() {
        return 1;
    }
    
    /**
     * Returns alpha, not a mean: the mean of a component depends on the alphas of the whole family (see
     * {@link DirichletFamily#getMean()}).
     */
    @Override public double getMean() {
        return alpha;
    }
    
    /**
     * Returns a sample of a gamma distribution with shape alpha and scale 1; {@link DirichletFamily} normalises the
     * samples of its members.
     */
    @Override public double getSample(Random randomGenerator) {
        return gammaForSampling.getSample(randomGenerator);
    }
    
    /**
     * Returns 0: the variance of a component depends on the alphas of the whole family (see
     * {@link DirichletFamily#getVariance()}).
     */
    @Override public double getVariance() {
        return 0;
    }
    
    public double getAlpha() {
        return alpha;
    }
    
    public void setAlpha(double alpha) {
        this.alpha = alpha;
        initializePdfForSampling();
    }
    
    @Override public double getMinimum() {
        return 0;
    }
    
    /**
     * @throws NotSupportedOperationException always: one component of a Dirichlet is not a
     * distribution over a number, so it has no interval.
     */
    @Override public DomainInterval getInterval(double p) {
        throw new NotSupportedOperationException(
                "one component of a Dirichlet is not a distribution over a number, so it has no interval");
    }
    
    private void initializePdfForSampling() {
        gammaForSampling = new GammaFunction(alpha, 1.0);
    }
    
    @Override public ProbDensFunction copy() {
        return new DirichletFunction(this);
    }
}
