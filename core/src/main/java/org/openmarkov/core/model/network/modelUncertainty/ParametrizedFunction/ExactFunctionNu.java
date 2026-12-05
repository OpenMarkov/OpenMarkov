package org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction;

import org.openmarkov.core.model.network.modelUncertainty.ExactFunctionDES;

/**
 * Parametrization of the Exact distribution which nu as a parameter
 *
 * @author cmyago
 * @version 2
 */

@ParametrizedFunctionType(distributionName = "Exact", parametrizationName = "Nu", parameters = {"nu"}, isValidForTTE = true)
public class ExactFunctionNu extends ExactFunctionDES {

    /**
     * Default constructor
     */
    public ExactFunctionNu() {
        super(0.0);
    }

    /**
     * Sets the parameters of the probability function
     *
     * @param params - parameters of the probability function
     */
    @Override
    public void setParameters(double[] params) {
        super.setParameters(params);
    }

    
    

}
