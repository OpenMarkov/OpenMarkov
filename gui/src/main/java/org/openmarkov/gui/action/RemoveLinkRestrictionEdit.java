package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.graphic.VisualNetwork;

import java.util.List;

/**
 * Edit that removes the restriction potential of the first selected link.
 */
public class RemoveLinkRestrictionEdit extends PNEdit {

    private final VisualNetwork visualNetwork;
    final List<VisualLink> links;

    /**
     * Creates a new edit that will remove the restriction potential from the first selected link.
     *
     * @param visualNetwork the visual network containing the selected links; at least one link must be selected
     */
    public RemoveLinkRestrictionEdit(VisualNetwork visualNetwork) {
        super(visualNetwork.getNetwork());
        this.visualNetwork = visualNetwork;
        this.links = visualNetwork.getSelectedLinks();
    }

    @Override
    protected void doEdit() {
        if (!links.isEmpty()) {
            Link<Node> link = links.getFirst().getLink();
            link.setRestrictionsPotential(null);
        }
    }
}
