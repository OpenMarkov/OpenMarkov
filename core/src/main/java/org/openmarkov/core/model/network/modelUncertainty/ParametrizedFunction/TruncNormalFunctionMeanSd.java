package org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction;

import org.openmarkov.core.model.network.modelUncertainty.TruncatedNormalFunction;

/**
 * Parametrization of the Normal distribution with mean and standard deviation. It is truncated to [0, +infinity):
 * the part of the density below 0 is removed and the rest is rescaled.
 *
 * @author cmyago
 * @version 1 20/10/2020 - only implemented the methods currently needed
 */
@ParametrizedFunctionType(distributionName = "Truncated Normal", parametrizationName = "Mean / Sd", parameters = {"mu", "sigma"}, isValidForTTE = true)
public class TruncNormalFunctionMeanSd extends TruncatedNormalFunction {

    /**
     * Default constructor
     */
    public TruncNormalFunctionMeanSd() {
        super(0.0, 0);
    }


//	/**
//	 * Sets the parameters of the probability function. There are two parameters mu and sigma.
//	 *
//	 * @param params - parameters[1]= mu and parameters[0] = sigma
//	 */
//	@Override
//	public void setParameters(double[] params) {
//		super.setParameters(params);
//	}


}
