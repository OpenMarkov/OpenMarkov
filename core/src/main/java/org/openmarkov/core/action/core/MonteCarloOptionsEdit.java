package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Edit that replaces the Monte Carlo options of the network's inference options.
 * @author cmyago
 * @version 1.0
 */
public class MonteCarloOptionsEdit extends PNEdit {

	private MonteCarloOptions newMonteCarloOptions;

	public MonteCarloOptionsEdit(ProbNet probNet, MonteCarloOptions options) {
		super(probNet);
		this.newMonteCarloOptions = options;
	}

	@Override public void doEdit() throws DoEditException {
		probNet.getInferenceOptions().setMonteCarloOptions(this.newMonteCarloOptions);

	}
}
