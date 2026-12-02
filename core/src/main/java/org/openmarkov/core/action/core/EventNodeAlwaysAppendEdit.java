package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;

/**
 * Edit that changes the {@code alwaysAppend} property of an event node.
 *
 * @author cmyago
 * @version 1.0 25/10/2020
 */

@SuppressWarnings("serial") public class EventNodeAlwaysAppendEdit extends PNEdit {

	/**
	 * The last 'alwaysAppend' before the edition
	 */
	private boolean lastAlwaysAppend;
	/**
	 * The new 'alwaysAppend' after the edition
	 */
	private boolean newAlwaysAppend;
	/**
	 * The edited node
	 */
	private Node node;

	public EventNodeAlwaysAppendEdit(Node node, boolean newAlwaysAppend) {
		super(node.getProbNet());
		this.lastAlwaysAppend = node.isAlwaysAppend();
		this.newAlwaysAppend = newAlwaysAppend;
		this.node = node;
	}

	@Override public void doEdit() throws DoEditException {
		node.setAlwaysAppend(newAlwaysAppend);
	}

	@Override public void undo() {
		super.undo();
		node.setAlwaysAppend(lastAlwaysAppend);
	}


}
