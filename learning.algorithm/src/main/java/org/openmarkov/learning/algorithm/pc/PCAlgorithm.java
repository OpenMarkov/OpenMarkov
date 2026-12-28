/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.pc;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.UnknownNullability;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.action.base.linkEdits.OrientLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.action.core.COrientLinksEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.algorithm.pc.independencetester.CausalDirectionTester;
import org.openmarkov.learning.algorithm.pc.independencetester.IndependenceTester;
import org.openmarkov.learning.algorithm.pc.util.NodePair;
import org.openmarkov.learning.core.util.LearningEditMotivation;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.core.util.ModelNetUse;
import org.openmarkov.learning.core.util.StringEditMotivation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PC (Peter-Clark) Algorithm for learning Bayesian Network structure.
 * This algorithm uses conditional independence tests to discover
 * the causal structure of a Bayesian Network.<p>
 * The algorithm works in three main phases:
 * <ol>
 * <li>INITIAL_PHASE: Discovering independence relations and removing links</li>
 * <li>HEAD_TO_HEAD_ORIENTATION: Orienting colliders (head-to-head links)</li>
 * <li>REMAINING_LINKS_ORIENTATION: Orienting remaining links to maintain DAG structure</li>
 * </ol>
 * <p>
 * Each phase is implemented by a dedicated class:
 * <ul>
 * <li>{@link SkeletonDiscovery} — skeleton discovery using PC-Stable</li>
 * <li>{@link ColliderOrientation} — v-structure (collider) detection and orientation</li>
 * <li>{@link MeekOrientation} — Meek rules R1/R2/R3 and fallback orientation</li>
 * </ul>
 *
 * @author Manuel Arias
 */
public class PCAlgorithm extends IndependenceRelationsAlgorithm
        implements PNEditListener {

    // Algorithm phases
    enum Phase {
        INITIAL_PHASE,
        HEAD_TO_HEAD_ORIENTATION,
        REMAINING_LINKS_ORIENTATION,
        ORIENTATION_FINISHED
    }

    // Core algorithm components
    /**
     * Cache for storing independence test results between nodes
     */
    protected final Map<NodePair, PCEditMotivation> cache;
    protected IndependenceTester independenceTester;

    /**
     * Significance level of the independence tests: when only positive edits are searched, a link is proposed for
     * removal only if the p-value of its test is above it.
     */
    protected double significanceLevel;

    /**
     * Optional causal direction tester for orienting remaining undirected links.
     * When non-null, it is used in the REMAINING_LINKS_ORIENTATION phase, for the links
     * that no Meek rule orients, to prefer the direction the tester supports over an
     * arbitrary choice.
     */
    CausalDirectionTester causalDirectionTester;

    private static final Logger logger = LogManager.getLogger(PCAlgorithm.class);

    /**
     * Current algorithm phase
     */
    private Phase phase;

    /** The phase whose edits the last search returned; it can be ahead of {@link #phase}. */
    private Phase searchPhase;

    /** The last orientation of a collider applied, whose own orientations are notified after it. */
    private COrientLinksEdit lastColliderEdit;

    // Phase delegates
    private final SkeletonDiscovery skeleton;
    private final ColliderOrientation colliders;
    private final MeekOrientation meek;

    /**
     * Constructor for the PC Algorithm. The algorithm registers itself as a listener of the edits of
     * {@code probNet}.
     *
     * @param probNet               Probabilistic Network to learn, initially it contains only the nodes.
     * @param caseDatabase          Database of cases
     * @param alpha                 The number added to every count when the parameters are learned
     * @param independenceTester    Independence test method
     * @param significanceLevel     Statistical significance level
     * @param causalDirectionTester Optional tester for orienting remaining links; may be null
     */
    public PCAlgorithm(
            ProbNet probNet,
            CaseDatabase caseDatabase,
            Double alpha,
            IndependenceTester independenceTester,
            Double significanceLevel,
            CausalDirectionTester causalDirectionTester) {

        super(probNet, caseDatabase, alpha);
        this.independenceTester = independenceTester;
        this.significanceLevel = significanceLevel;
        this.causalDirectionTester = causalDirectionTester;
        this.probNet.getPNESupport().addListener(this);

        cache = new HashMap<>();
        this.phase = Phase.INITIAL_PHASE;
        this.searchPhase = Phase.INITIAL_PHASE;

        this.skeleton = new SkeletonDiscovery(this);
        this.colliders = new ColliderOrientation(this);
        this.meek = new MeekOrientation(this);
    }

    /**
     * Initializes the algorithm: sets the undirected graph the search starts from (see
     * {@link IndependenceRelationsAlgorithm#init}) and resets the phase, the cache of
     * independence tests and the edit history, so that the search starts from the beginning.
     */
    @Override
    public void init(ModelNetUse modelNetUse) {
        super.init(modelNetUse);
        phase = Phase.INITIAL_PHASE;
        searchPhase = Phase.INITIAL_PHASE;
        cache.clear();
        skeleton.resetState();
        resetHistory();
    }

    // ---- Public API ----

    /**
     * Method that returns the best edit in each step of the algorithm or null
     * if there are no more edits to consider. When the current phase has none,
     * it returns the best edit of the next phase without moving to it.
     *
     * @param onlyAllowedEdits  if true, only allowed edits are considered
     * @param onlyPositiveEdits if true, only positive edits are considered
     * @return LearningEditProposal, or null if no edits are available.
     */
    @Override
    public LearningEditProposal getBestEdit(
    		boolean onlyAllowedEdits,
    		boolean onlyPositiveEdits) {

    	resetHistory();
        skeleton.resetState();

        Phase currentPhase = phase;
        LearningEditProposal bestEditProposal = nextEdit(onlyAllowedEdits, onlyPositiveEdits);
        searchPhase = phase;
        phase = currentPhase;
        return bestEditProposal;
    }

    /**
     * Method that returns the next best edit of the phase of the last search, or
     * null if there are no more edits to consider in it (depending on the
     * arguments it receives). It does not move the algorithm to another phase.
     *
     * @param onlyAllowedEdits  if true, only allowed edits are considered
     * @param onlyPositiveEdits if true, only positive edits are considered
     * @return LearningEditProposal
     */
    @Override
    public LearningEditProposal getNextEdit(
    		boolean onlyAllowedEdits,
    		boolean onlyPositiveEdits) {
        Phase currentPhase = phase;
        phase = searchPhase;
        LearningEditProposal bestEditProposal = nextEdit(onlyAllowedEdits, onlyPositiveEdits);
        boolean movedOn = phase != searchPhase;
        phase = currentPhase;
        return movedOn ? null : bestEditProposal;
    }

    /**
     * Applies the edits left in the phase whose edits the table shows, which is the next one when the current phase
     * has none left, and moves on to the phase whose edits come after them.
     */
    @Override
    public void runTillNextPhase() {
        LearningEditProposal bestEditProposal = getBestEdit(true, true);
        Phase phaseToComplete = searchPhase;
        while (bestEditProposal != null && searchPhase == phaseToComplete) {
            PNEdit bestEdit = bestEditProposal.getEdit();
            try {
                bestEdit.executeEdit();
            } catch (DoEditException exception) {
                logger.debug("Edit not allowed by constraint, skipping: {}", bestEdit, exception);
            }
            bestEditProposal = getBestEdit(true, true);
        }
        phase = searchPhase;
    }

    private LearningEditProposal nextEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        LearningEditProposal bestEditProposal;
        do {
            bestEditProposal = getOptimalEdit(onlyAllowedEdits, onlyPositiveEdits);
        } while (bestEditProposal != null && isBlocked(bestEditProposal)); // Skip blocked edits
        return bestEditProposal;
    }

    /**
     * Finds the optimal edit based on current algorithm phase.
     * <p>
     * For {@code INITIAL_PHASE}, delegates to {@link SkeletonDiscovery}.
     * For orientation phases, delegates to {@link ColliderOrientation} or
     * {@link MeekOrientation} as appropriate. When the current phase has no edit
     * left, moves the algorithm to the next phase and searches there.
     *
     * @param onlyAllowedEdits  if true, only allowed edits are considered
     * @param onlyPositiveEdits if true, only positive edits are considered
     * @return LearningEditProposal, or null when no phase has an edit left
     */
    public LearningEditProposal getOptimalEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        if (phase == Phase.INITIAL_PHASE) {
            LearningEditProposal proposal = skeleton.findEdit(onlyAllowedEdits, onlyPositiveEdits);
            if (proposal != null) {
                return proposal;
            }
            return transitionToNextPhase(onlyAllowedEdits);
        }

        // Orientation phases: no depth-iteration needed; loop is just a safety bound.
        int adjacencySize = 0;
        LearningEditProposal bestEditProposal;
        while (maxOfAdjacencies() > adjacencySize) {
            bestEditProposal = findBestEditInCurrentPhase(onlyAllowedEdits);
            if (bestEditProposal != null) {
                return bestEditProposal;
            }
            adjacencySize++;
        }

        return transitionToNextPhase(onlyAllowedEdits);
    }

    /**
     * Returns the next orientation of a collider (head-to-head links). When there is none and
     * no collider orientation has been returned since the edit history was last reset, it moves
     * the algorithm to the orientation of the remaining links and returns the first of them,
     * moving to the end of the orientation when there is none either.
     *
     * @param onlyAllowedEdits if true, only allowed orientations are considered
     * @return LearningEditProposal the orientation edit, or null if there is none
     */
    public LearningEditProposal getOrientationEdit(boolean onlyAllowedEdits) {
        LearningEditProposal bestEdit = colliders.findEdit(onlyAllowedEdits);
        if (bestEdit == null) {
            if (!colliders.hasProducedEdits()) {
                phase = Phase.REMAINING_LINKS_ORIENTATION;
                LearningEditProposal p = meek.findEdit(onlyAllowedEdits);
                if (p == null && !meek.hasProducedEdits()) {
                    phase = Phase.ORIENTATION_FINISHED;
                }
                return p;
            }
        }
        return bestEdit;
    }

    /**
     * Returns the motivation of the edit: the cached independence test for a link removal, and a
     * text for a collider orientation or for an orientation of a remaining link; null for any other edit.
     */
    @Override public LearningEditMotivation getMotivation(PNEdit edit) {
        Node nodeX, nodeY, nodeZ;
        LearningEditMotivation motivation = null;
        if (edit instanceof RemoveLinkEdit removeLinkEdit) {
            nodeX = probNet.getNode(removeLinkEdit.getVariableFrom());
            nodeY = probNet.getNode(removeLinkEdit.getVariableTo());
            motivation = cache.get(new NodePair(nodeX, nodeY));

        } else if (edit instanceof COrientLinksEdit compoundDirectLinkEdit) {
            nodeX = probNet.getNode(((OrientLinkEdit) compoundDirectLinkEdit.getEdits()
                                                                            .findFirst()
                                                                            .get()).getVariableFrom());
            nodeZ = probNet.getNode(((OrientLinkEdit) compoundDirectLinkEdit.getEdits()
                                                                            .findFirst()
                                                                            .get()).getVariableTo());
            nodeY = probNet.getNode(((OrientLinkEdit) compoundDirectLinkEdit.getEdits()
                                                                            .skip(1)
                                                                            .findFirst()
                                                                            .get()).getVariableFrom());
            motivation = new StringEditMotivation(
                    "Sep. set {" + nodeX.getName() + ", " + nodeY.getName() + "} does not contain variable: "
                            + nodeZ.getName());
        }
        if (edit instanceof OrientLinkEdit) {
            motivation = new StringEditMotivation("Meek orientation rule");
        }
        return motivation;
    }

    @Override public int getPhase() {
        return phase.ordinal();
    }

    @Override public boolean isLastPhase() {
        return (phase.ordinal() >= Phase.REMAINING_LINKS_ORIENTATION.ordinal());
    }

    /** The tests done so far are remembered too, with the phase. */
    @Override public Runnable rememberState() {
        Map<NodePair, PCEditMotivation> cacheNow = new HashMap<>(cache);
        Phase phaseNow = phase;
        Phase searchPhaseNow = searchPhase;
        COrientLinksEdit lastColliderEditNow = lastColliderEdit;
        return () -> {
            cache.clear();
            cache.putAll(cacheNow);
            phase = phaseNow;
            searchPhase = searchPhaseNow;
            lastColliderEdit = lastColliderEditNow;
            skeleton.resetState();
            resetHistory();
        };
    }

    // ---- PNEditListener callbacks ----
    // CRITICAL: CompoundEdit guard pattern.
    // When flattenEdit notifies sub-edits of a COrientLinksEdit, the order is:
    //   compound first, then sub-edits (OrientLinkEdits).
    // The guards below (lastColliderEdit / phase != INITIAL_PHASE) prevent
    // sub-edit notifications from overriding the phase set by the compound handler.

    @Override public void stopListening() {
        probNet.getPNESupport().removeListener(this);
    }
    
    @Override public void afterEditExecutes(@UnknownNullability PNEdit edit) {
        if (edit instanceof RemoveLinkEdit removeLinkEdit) {
            skeleton.onEditExecuted(removeLinkEdit);
            phase = Phase.INITIAL_PHASE;
        }
        //An AddLinkEdit can only be done by the user. Just undirect the link
        if (edit instanceof AddLinkEdit addLinkEdit) {
            Node nodeX = probNet.getNode(addLinkEdit.getVariableFrom());
            Node nodeY = probNet.getNode(addLinkEdit.getVariableTo());
            probNet.removeLink(nodeX, nodeY, true);
            probNet.addLink(nodeX, nodeY, false);
            phase = Phase.INITIAL_PHASE;
            skeleton.onEditExecuted(addLinkEdit);
        } else if (edit instanceof COrientLinksEdit colliderEdit) {
            // After applying a v-structure orientation, the search goes on in HEAD_TO_HEAD_ORIENTATION.
            phase = Phase.HEAD_TO_HEAD_ORIENTATION;
            lastColliderEdit = colliderEdit;
        } else if (edit instanceof OrientLinkEdit) {
            // After applying a remaining-link orientation, the search goes on in REMAINING_LINKS_ORIENTATION.
            // The orientations of a collider are notified after the collider itself, and keep its phase.
            boolean partOfTheLastCollider = lastColliderEdit != null
                    && lastColliderEdit.getEdits().anyMatch(colliderPart -> colliderPart == edit);
            if (!partOfTheLastCollider) {
                phase = Phase.REMAINING_LINKS_ORIENTATION;
            }
        }
        resetHistory();
    }

    /** A redone edit leaves the algorithm as the edit did when it executed. */
    @Override public void afterRedoingEdit(PNEdit edit) {
        afterEditExecutes(edit);
    }

    @Override public void afterUndoingEdit(PNEdit edit) {
        if (edit instanceof RemoveLinkEdit removeLinkEdit) {
            phase = Phase.INITIAL_PHASE;
            skeleton.onEditUndone(removeLinkEdit);
        } else if (edit instanceof AddLinkEdit addLinkEdit) {
            Node nodeX = probNet.getNode(addLinkEdit.getVariableFrom());
            Node nodeY = probNet.getNode(addLinkEdit.getVariableTo());
            probNet.removeLink(nodeX, nodeY, false);
            phase = Phase.INITIAL_PHASE;
            skeleton.onEditUndone(addLinkEdit);
        } else if (edit instanceof COrientLinksEdit) {
            phase = Phase.INITIAL_PHASE;
        } else if (edit instanceof OrientLinkEdit) {
            // Guard: when flattenEdit notifies sub-edits of a COrientLinksEdit, the compound
            // handler above fires first and sets INITIAL_PHASE.  Sub-edits must not override that.
            if (phase != Phase.INITIAL_PHASE) {
                phase = Phase.HEAD_TO_HEAD_ORIENTATION;
            }
        }
        resetHistory();
    }

    // ---- Phase dispatch and transitions ----

    /**
     * Dispatches orientation-phase best-edit search (HEAD_TO_HEAD / REMAINING).
     */
    private LearningEditProposal findBestEditInCurrentPhase(boolean onlyAllowedEdits) {
        return switch (phase) {
            case HEAD_TO_HEAD_ORIENTATION -> getOrientationEdit(onlyAllowedEdits);
            case REMAINING_LINKS_ORIENTATION -> {
                LearningEditProposal p = meek.findEdit(onlyAllowedEdits);
                if (p == null && !meek.hasProducedEdits()) {
                    phase = Phase.ORIENTATION_FINISHED;
                }
                yield p;
            }
            default -> null;
        };
    }

    /**
     * Transitions the algorithm to the next phase when no more edits are available
     * in the current one.
     */
    private LearningEditProposal transitionToNextPhase(boolean onlyAllowedEdits) {
        return switch (phase) {
            case INITIAL_PHASE -> {
                phase = Phase.HEAD_TO_HEAD_ORIENTATION;
                yield getOrientationEdit(onlyAllowedEdits);
            }
            case HEAD_TO_HEAD_ORIENTATION -> {
                phase = Phase.REMAINING_LINKS_ORIENTATION;
                LearningEditProposal p = meek.findEdit(onlyAllowedEdits);
                if (p == null && !meek.hasProducedEdits()) {
                    phase = Phase.ORIENTATION_FINISHED;
                }
                yield p;
            }
            case REMAINING_LINKS_ORIENTATION -> {
                phase = Phase.ORIENTATION_FINISHED;
                yield null;
            }
            case ORIENTATION_FINISHED -> null;
        };
    }

    /**
     * Clears the edits history across all phase delegates.
     */
    protected void resetHistory() {
        skeleton.resetHistory();
        colliders.resetHistory();
        meek.resetHistory();
    }

    // ---- Package-private accessors for phase classes ----
    // These are necessary because probNet, caseDatabase, isBlocked, and isAllowed
    // are protected in LearningAlgorithm (a different package), so they are not
    // accessible through a PCAlgorithm reference from non-subclasses in this package.

    void checkTheLearningIsNotStopped() {
        checkNotStopped();
    }

    ProbNet net() { return probNet; }
    CaseDatabase database() { return caseDatabase; }
    boolean checkBlocked(LearningEditProposal p) { return isBlocked(p); }
    boolean checkAllowed(PNEdit e) { return isAllowed(e); }

    /**
     * Returns the network's nodes sorted alphabetically by name.
     * Ensures deterministic iteration order regardless of insertion order.
     */
    List<Node> sortedNodes() {
        List<Node> nodes = new ArrayList<>(probNet.getNodes());
        nodes.sort(Comparator.comparing(Node::getName));
        return nodes;
    }

    /**
     * Returns a sorted copy of the given node list (alphabetical by name).
     */
    static List<Node> sorted(List<Node> nodes) {
        List<Node> copy = new ArrayList<>(nodes);
        copy.sort(Comparator.comparing(Node::getName));
        return copy;
    }

    /**
     * Returns the network's links sorted by (from-name, to-name).
     * Ensures deterministic iteration order for orientation phases.
     */
    List<Link<Node>> sortedLinks() {
        List<Link<Node>> links = new ArrayList<>(probNet.getLinks());
        links.sort(Comparator.comparing((Link<Node> l) -> l.getFrom().getName())
                .thenComparing(l -> l.getTo().getName()));
        return links;
    }

    /**
     * Checks whether an orientation is structurally allowed (no cycle creation, plus constraint check).
     */
    boolean isOrientationAllowed(OrientLinkEdit orientLinkEdit) {
        Node sourceNode = probNet.getNode(orientLinkEdit.getVariableFrom());
        Node destinationNode = probNet.getNode(orientLinkEdit.getVariableTo());
        return (
                !probNet.existsPath(destinationNode, sourceNode, true, Collections.emptyList()) && isAllowed(orientLinkEdit)
        );
    }

    // ---- Utilities ----

    /**
     * Returns the largest number of neighbors of a node of the network.
     */
    private int maxOfAdjacencies() {
        int max = 0;
        for (Node node : probNet.getNodes()) {
            int adjacents = node.getNumNeighbors();
            if (adjacents > max)
                max = adjacents;
        }
        return max;
    }

    /**
     * Returns a list of the subsets of size {@code subSetsSize} of the given set,
     * each one with its nodes in the order of {@code set}
     *
     * @param set         {@code List} of
     *                    {@code Node} from which extract the subsets.
     * @param subSetsSize size of the subsets.
     * @return {@code List} of {@code List} of
     * {@code Node}. Each {@code List} of {@code Node}
     * is one of the subsets of size {@code subSetsSize}.
     */
    public static List<List<Node>> subSetsOfSize(List<Node> set, int subSetsSize) {

        List<List<Node>> subSets = new ArrayList<>();
        List<Node> subSet = new ArrayList<>();
        boolean found = true;
        int[] indexSubSet = new int[subSetsSize];

        //Add the empty set
        if (subSetsSize == 0) {
            subSets.add(new ArrayList<>());
        }

        if ((subSetsSize > 0) && (subSetsSize <= set.size())) {
            for (int i = 0; i < subSetsSize; i++) {
                indexSubSet[i] = i;
                subSet.add(set.get(i));
            }
            subSets.add(subSet);

            if (subSetsSize < set.size()) {
                while (found) {
                    found = false;

                    for (int i = subSetsSize - 1; i >= 0; i--) {
                        if (indexSubSet[i] < (set.size() + (i - subSetsSize))) {
                            indexSubSet[i] = indexSubSet[i] + 1;

                            if (i < (subSetsSize - 1)) {
                                for (int j = i + 1; j < subSetsSize; j++) {
                                    indexSubSet[j] = indexSubSet[j - 1] + 1;
                                }
                            }

                            found = true;
                            break;
                        }
                    }

                    if (found) {
                        subSet = new ArrayList<>();
                        for (int k = 0; k < subSetsSize; k++) {
                            subSet.add(set.get(indexSubSet[k]));
                        }

                        subSets.add(subSet);
                    }
                }
            }
        }

        return subSets;
    }

    /**
     * Given a RemoveLinkEdit, this method returns the removal of the undirected link
     * between the same two nodes, with the nodes in the inverse order. For example,
     * if the parameter edit is a RemoveLinkEdit A-&gt;B or A-B, it returns the
     * RemoveLinkEdit B-A
     *
     * @param edit RemoveLinkEdit to be inverted
     * @return undirected RemoveLinkEdit with the nodes in the inverse order
     */
    public RemoveLinkEdit inverseEdit(RemoveLinkEdit edit) {
        return new RemoveLinkEdit(probNet, edit.getVariableTo(), edit.getVariableFrom(), false);
    }

    /**
     * Checks whether {@code consideredEdits} contains {@code edit} or the removal of
     * the link between the same nodes in the inverse order, directed like {@code edit}.
     *
     * @return true if the edit has already been considered, false otherwise
     */
    public boolean alreadyConsidered(BaseLinkEdit edit, Set<PNEdit> consideredEdits) {
        BaseLinkEdit inverseEdit = new RemoveLinkEdit(probNet, edit.getVariableTo(), edit.getVariableFrom(),
                                                      edit.isDirected());
        return consideredEdits.contains(edit) || consideredEdits.contains(inverseEdit);
    }
}
