package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.core.PurposeEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PurposeType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Constraint that allows at most one event node whose purpose is the initial event, and requires that node to have
 * no parents.
 * @author cmyago - cmyago adapted it from NoSelfLoop - 26/01/2020 - this constraint is only used in DESNets
 */
public class OnlyOneOrphanInitialEvent extends PNConstraint {
	
	@Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		List<Node> initialEventList = initialEvents(probNet);
		if ((initialEventList.size()>1)
				|| ((initialEventList.size()==1) && initialEventList.get(0).getNumParents()>0)) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyOneOrphanInitialEventException(this, initialEventList));
		}
	}
	
	/**
	 * Refuses a directed link into the initial event, and making initial an event that has parents or when another
	 * event is already the initial one.
	 */
	@Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
		if (edit instanceof AddLinkEdit addLink) {
			if (addLink.isDirected() && isInitialEvent(addLink.getNodeTo())) {
				constraintChecker.addException(new ConstraintViolatedException.OnlyOneOrphanInitialEventException(this, List.of(addLink.getNodeFrom(), addLink.getNodeTo())));
			}
		} else if (edit instanceof PurposeEdit purposeEdit) {
			Node node = purposeEdit.getNode();
			if (node.getNodeType() == NodeType.EVENT && purposeEdit.getNewPurpose().equals(PurposeType.INITIAL_EVENT.getName())) {
				List<Node> initialEvents = initialEvents(edit.getProbNet());
				initialEvents.remove(node);
				if (!initialEvents.isEmpty() || node.getNumParents() > 0) {
					initialEvents.add(0, node);
					constraintChecker.addException(new ConstraintViolatedException.OnlyOneOrphanInitialEventException(this, initialEvents));
				}
			}
		}
	}
	
	private static List<Node> initialEvents(GraphNetwork probNet) {
		return probNet.getNodes(NodeType.EVENT).stream().filter(OnlyOneOrphanInitialEvent::isInitialEvent).collect(Collectors.toList());
	}
	
	private static boolean isInitialEvent(Node node) {
		return node.getNodeType() == NodeType.EVENT && node.getPurpose().equals(PurposeType.INITIAL_EVENT.getName());
	}
	
}
