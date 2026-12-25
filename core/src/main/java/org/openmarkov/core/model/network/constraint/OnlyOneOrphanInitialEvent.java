package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.ProbNet;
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
		List<Node> initialEvents = initialEvents(probNet);
		if (initialEvents.size() > 1) {
			constraintChecker.addException(new ConstraintViolatedException.SeveralInitialEvents(this, initialEvents));
		}
		for (Node initialEvent : initialEvents) {
			if (initialEvent.getNumParents() > 0) {
				constraintChecker.addException(new ConstraintViolatedException.InitialEventWithParents(this, initialEvent));
			}
		}
	}
	
	/**
	 * Refuses a directed link into the initial event, and making initial an event that has parents or when another
	 * event is already the initial one.
	 */
	@Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
		if (change instanceof NetworkChange.LinkAdded link && link.directed() && isInitialEvent(link.to())) {
			constraintChecker.addException(new ConstraintViolatedException.InitialEventWithParents(this, link.to()));
		}
		if (change instanceof NetworkChange.PurposeChanged purpose) {
			Node node = purpose.node();
			if (node.getNodeType() == NodeType.EVENT && purpose.newPurpose().equals(PurposeType.INITIAL_EVENT.getName())) {
				List<Node> otherInitialEvents = initialEvents(network);
				otherInitialEvents.remove(node);
				if (!otherInitialEvents.isEmpty()) {
					constraintChecker.addException(new ConstraintViolatedException.SeveralInitialEvents(this, otherInitialEvents));
				}
				if (node.getNumParents() > 0) {
					constraintChecker.addException(new ConstraintViolatedException.InitialEventWithParents(this, node));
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
