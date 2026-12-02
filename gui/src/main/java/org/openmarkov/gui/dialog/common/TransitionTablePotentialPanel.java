package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;

/**
 * Panel that shows and edits the table of the {@link TransitionTablePotential} of a node, without the option of
 * writing functions in its cells.
 * @author cmyago
 * @version 1.0 - cmyago - 24/03/2019 - only one TableWithEventsPanel
 * 04/10/2023 FIXME Check if it complies with OM wiki
 */
@SuppressWarnings("serial") @PotentialPanelPlugin(potentialClasses = TransitionTablePotential.class)
public class TransitionTablePotentialPanel
		extends TableWithEventsPanel {

	/**
	 * Creates the panel for {@code node}. If the first potential of the node is not a TransitionTablePotential, it is
	 * replaced in the node, without an edit, by a new one on the same variables.
	 */
	public TransitionTablePotentialPanel(Node node) {
		//When removing a link a uniform potential is returned which cannot be cast to TableWithEvents
		//FIXME 29/08/2023; functions not allowed
		super(node, replaceUniform(node),false);
	}

	/**
	 * Replaces the first potential of the node, when it is not a TransitionTablePotential (such as the uniform
	 * potential a node can get when a link is added or removed), with a new TransitionTablePotential on the same variables.
	 * If the node already has a TransitionTablePotential, nothing is done.
	 * @param node whose Potential is checked
	 * @return the TransitionTablePotential associated to the node
	 */
	private static TransitionTablePotential replaceUniform(Node node){
		 Potential firstPotential = node.getPotentials().get(0);
		 if (!(firstPotential instanceof TransitionTablePotential )){
			 node.setPotential(new TransitionTablePotential(node.getPotentials().get(0).getVariables()));
		 }
		 return (TransitionTablePotential) node.getPotentials().get(0);
	}

}




