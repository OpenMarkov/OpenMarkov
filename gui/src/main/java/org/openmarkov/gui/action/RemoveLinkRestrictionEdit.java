package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Edit that removes the restriction potential of a link.
 */
public class RemoveLinkRestrictionEdit extends PNEdit {

    private final Link<Node> link;

    /**
     * Creates a new edit that will remove the restriction potential of {@code link}, a link of {@code probNet}.
     */
    public RemoveLinkRestrictionEdit(ProbNet probNet, Link<Node> link) {
        super(probNet);
        this.link = link;
    }

    @Override
    protected void doEdit() {
        this.link.setRestrictionsPotential(null);
    }
}
