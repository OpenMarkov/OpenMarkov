/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.pc;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.learning.algorithm.pc.util.NodePair;
import org.openmarkov.learning.core.util.LearningEditProposal;

import java.util.*;

/**
 * Implements the skeleton discovery phase (INITIAL_PHASE) of the PC algorithm.
 * <p>
 * Uses the PC-Stable variant: adjacency snapshots are frozen at the start of each
 * conditioning-set depth level so that all pairs at depth d are tested with the same
 * candidates, regardless of which edges have been removed at that depth.
 * Each pair is tested with the conditioning sets taken from the neighbors of both of its
 * nodes, so the skeleton does not depend on which of the two comes first. Only an exact
 * tie between two tests is still resolved by the order of the nodes.
 * <p>
 * The test of a pair is the best one of the first depth where one is above the significance
 * level or, if there is none, of the last depth. It depends only on the network, not on the
 * edits that led to it.
 *
 * @author Manuel Arias
 */
class SkeletonDiscovery {

    /** Score cached for a pair of nodes whose link has been removed. */
    static final int ALREADY_DONE = -1;

    private final PCAlgorithm pc;

    /**
     * PC-Stable: current conditioning-set depth being explored.
     * Persists across calls to {@link #findEdit} until {@link #resetState} so all removals
     * at depth d are found before advancing to depth d+1.
     */
    private int stableDepth = 0;

    /**
     * PC-Stable: snapshot of each node's neighbors at the start of {@link #stableDepth}.
     * Independence tests at depth d always use this frozen snapshot as the candidate
     * conditioning set, not the (potentially modified) live adjacency.
     * {@code null} means the snapshot has not been taken yet for the current depth.
     */
    private Map<Node, List<Node>> stableAdjSnapshot = null;

    private final Set<PNEdit> lastRemovedEdits = new HashSet<>();

    /**
     * For each edit that removed or added a link, the tests it changes, as they were before it. Kept only while
     * the network can undo its edits.
     */
    private final Map<BaseLinkEdit, Map<NodePair, PCEditMotivation>> testsBefore = new IdentityHashMap<>();

    SkeletonDiscovery(PCAlgorithm pc) {
        this.pc = pc;
    }

    /**
     * Finds the best edit for the skeleton discovery phase.
     * <p>
     * Iterates over increasing conditioning-set depths using a frozen adjacency snapshot
     * per depth, so that removals within a depth do not affect the conditioning sets used
     * for other pairs at the same depth.
     * <p>
     * The removals whose test is above the significance level come first, whether or not only
     * positive edits are asked for; the others come after them, once every depth is explored.
     *
     * @return the best removal proposal, or {@code null} when no more removals are possible
     */
    LearningEditProposal findEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        if (stableAdjSnapshot == null) {
            takeAdjacencySnapshot();
        }

        while (hasAnyPairAtDepth(stableDepth)) {
            separationSetsLogic(stableDepth);
            LearningEditProposal proposal = getOptimalEditFromCache(onlyAllowedEdits, true);
            if (proposal != null) {
                return proposal;
            }
            stableDepth++;
            takeAdjacencySnapshot();
        }

        return onlyPositiveEdits ? null : getOptimalEditFromCache(onlyAllowedEdits, false);
    }

    /**
     * Resets the PC-Stable skeleton state (depth counter and snapshot).
     * Must be called whenever the skeleton phase is restarted from scratch.
     */
    void resetState() {
        stableDepth = 0;
        stableAdjSnapshot = null;
    }

    void resetHistory() {
        lastRemovedEdits.clear();
    }

    /**
     * Called when a {@link RemoveLinkEdit} is executed or redone: marks the pair as done in the cache,
     * invalidates neighbors whose conditioning set included the removed node, and resets
     * skeleton state so the next call restarts at depth 0 with a fresh snapshot.
     */
    void onEditExecuted(RemoveLinkEdit edit) {
        Node nodeX = pc.net().getNode(edit.getVariableFrom());
        Node nodeY = pc.net().getNode(edit.getVariableTo());

        rememberTestsBefore(edit);
        PCEditMotivation cachedScore = pc.cache.get(new NodePair(nodeX, nodeY));
        List<Node> separationSet = cachedScore != null ? cachedScore.getSeparationSet() : new ArrayList<>();
        pc.cache.put(new NodePair(nodeX, nodeY), new PCEditMotivation(ALREADY_DONE, separationSet));

        // Invalidate cached tests whose separation set contained X or Y,
        // since those conditioning sets may no longer be subsets of the new adjacency.
        invalidateNeighborCache(nodeX, nodeY);
        invalidateNeighborCache(nodeY, nodeX);

        resetState();
    }

    /**
     * Called when the user adds a link, or redoes it: forgets the tests of the pairs with either of its nodes,
     * whose conditioning sets are now others. A link that had been removed stays marked as done.
     */
    void onEditExecuted(AddLinkEdit edit) {
        rememberTestsBefore(edit);
        pc.cache.entrySet().removeIf(entry -> entry.getValue().getScore() != ALREADY_DONE
                && isChangedBy(edit, entry.getKey(), entry.getValue()));
        resetState();
    }

    /** Called when the removal or the addition of a link is undone: leaves the tests as they were before it. */
    void onEditUndone(BaseLinkEdit edit) {
        restoreTestsBefore(edit);
        resetState();
    }

    // ---- internal ----

    /** Keeps the tests that the edit changes or, if it had been executed before, leaves them as they were then. */
    private void rememberTestsBefore(BaseLinkEdit edit) {
        if (testsBefore.containsKey(edit)) {
            restoreTestsBefore(edit);
        } else if (pc.net().getPNESupport().isWithUndo()) {
            Map<NodePair, PCEditMotivation> tests = new HashMap<>();
            pc.cache.forEach((pair, test) -> {
                if (isChangedBy(edit, pair, test)) {
                    tests.put(pair, test);
                }
            });
            testsBefore.put(edit, tests);
        }
    }

    private void restoreTestsBefore(BaseLinkEdit edit) {
        pc.cache.entrySet().removeIf(entry -> isChangedBy(edit, entry.getKey(), entry.getValue()));
        pc.cache.putAll(testsBefore.getOrDefault(edit, Map.of()));
    }

    /**
     * Returns true for the pair of the edit and for the pairs with either of its nodes, except those whose link
     * is already removed.
     */
    private boolean isChangedBy(BaseLinkEdit edit, NodePair pair, PCEditMotivation test) {
        Node nodeX = pc.net().getNode(edit.getVariableFrom());
        Node nodeY = pc.net().getNode(edit.getVariableTo());
        boolean withX = pair.contains(nodeX), withY = pair.contains(nodeY);
        return withX && withY || (withX || withY) && test.getScore() != ALREADY_DONE;
    }

    private void invalidateNeighborCache(Node node, Node removedNeighbor) {
        for (Node neighborNode : PCAlgorithm.sorted(node.getNeighbors())) {
            NodePair pair = new NodePair(node, neighborNode);
            PCEditMotivation neighborScore = pc.cache.get(pair);
            if (neighborScore != null && neighborScore.getScore() != ALREADY_DONE
                    && neighborScore.getSeparationSet().contains(removedNeighbor)) {
                pc.cache.remove(pair);
            }
        }
    }

    private void takeAdjacencySnapshot() {
        stableAdjSnapshot = new HashMap<>();
        for (Node node : pc.net().getNodes()) {
            stableAdjSnapshot.put(node, PCAlgorithm.sorted(node.getNeighbors()));
        }
    }

    /**
     * Returns true if there is at least one currently-present undirected edge (X-Y)
     * for which the snapshot conditioning set {@code snapshot[X] \ {Y}} has at least
     * {@code depth} elements and the edge has not yet been removed.
     */
    private boolean hasAnyPairAtDepth(int depth) {
        for (Node nodeX : pc.sortedNodes()) {
            List<Node> snapshotNeighbors = stableAdjSnapshot.getOrDefault(nodeX, Collections.emptyList());
            if (snapshotNeighbors.size() - 1 < depth) {
                continue;
            }
            for (Node nodeY : PCAlgorithm.sorted(nodeX.getSiblings())) {
                PCEditMotivation m = pc.cache.get(new NodePair(nodeX, nodeY));
                if (m == null || m.getScore() != ALREADY_DONE) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Iterates through all currently-present undirected edges (X-Y) and tests
     * independence at the given depth using the PC-Stable frozen snapshot.
     * Each edge is handled once, with the neighbors of both of its nodes.
     */
    private void separationSetsLogic(int adjacencySize) {
        Set<NodePair> handledPairs = new HashSet<>();
        for (Node nodeX : pc.sortedNodes()) {
            for (Node nodeY : PCAlgorithm.sorted(nodeX.getSiblings())) {
                if (!handledPairs.add(new NodePair(nodeX, nodeY))) {
                    continue;
                }

                RemoveLinkEdit removeLinkEdit = new RemoveLinkEdit(
                        pc.net(), nodeX.getVariable(), nodeY.getVariable(), false);

                if (!pc.alreadyConsidered(removeLinkEdit, lastRemovedEdits)) {
                    PCEditMotivation motivation = pc.cache.get(new NodePair(nodeX, nodeY));
                    if (motivation == null || (motivation.getScore() != ALREADY_DONE
                            && motivation.getScore() <= pc.significanceLevel
                            && motivation.getSeparationSet().size() < adjacencySize)) {
                        evaluateSeparationSets(nodeX, nodeY, adjacencySize);
                    }
                }
            }
        }
    }

    /** Neighbors of {@code node} in the frozen snapshot, without {@code other}. */
    private List<Node> snapshotNeighborsWithout(Node node, Node other) {
        List<Node> neighbors = new ArrayList<>(stableAdjSnapshot.getOrDefault(node, Collections.emptyList()));
        neighbors.remove(other);
        return neighbors;
    }

    /**
     * Evaluates separation sets for a given pair of nodes and updates the cache.
     * The candidate sets are the subsets of the neighbors of X and those of the neighbors of Y.
     * Always caches the best separation set found regardless of the significance level;
     * the significance level is applied later, by {@link #separationSetsLogic} and
     * {@link #getOptimalEditFromCache}. Nothing is cached when no test scores above 0.
     */
    private void evaluateSeparationSets(Node nodeX, Node nodeY, int adjacencySize) {
        double bestScore = 0.0;
        List<Node> bestScoreSeparationSet = null;

        // A set of neighbors of both nodes is tested only once
        Set<List<Node>> separationSets = new LinkedHashSet<>(
                PCAlgorithm.subSetsOfSize(snapshotNeighborsWithout(nodeX, nodeY), adjacencySize));
        separationSets.addAll(PCAlgorithm.subSetsOfSize(snapshotNeighborsWithout(nodeY, nodeX), adjacencySize));

        for (List<Node> separationSet : separationSets) {
            pc.checkTheLearningIsNotStopped();
            double linkScore = pc.independenceTester.test(pc.database(), nodeX, nodeY, separationSet);
            if (linkScore > bestScore) {
                bestScore = linkScore;
                bestScoreSeparationSet = separationSet;
            }
        }

        if (bestScoreSeparationSet != null) {
            pc.cache.put(new NodePair(nodeX, nodeY),
                    new PCEditMotivation(bestScore, bestScoreSeparationSet));
        }
    }

    /**
     * Returns the optimal edit from the cache, according to the PC algorithm: the removal of the link
     * whose cached test is greatest (see {@link PCEditMotivation#compareTo}) among the links that are
     * not blocked and have not been returned since the history was last reset, and records it as
     * returned. With onlyPositiveEdits, only tests whose p-value is above the significance level count;
     * with onlyAllowedEdits, only removals that the constraints allow. Returns null if there is none.
     */
    LearningEditProposal getOptimalEditFromCache(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        PCEditMotivation bestMotivation = null;
        LearningEditProposal bestEditProposal = null;

        for (Node nodeX : pc.sortedNodes()) {
            for (Node nodeY : PCAlgorithm.sorted(nodeX.getSiblings())) {
                PCEditMotivation motivation = pc.cache.get(new NodePair(nodeX, nodeY));
                if (!isCandidateMotivation(motivation, bestMotivation, onlyPositiveEdits)) {
                    continue;
                }

                RemoveLinkEdit removeLinkEdit =
                        new RemoveLinkEdit(pc.net(), nodeX.getVariable(), nodeY.getVariable(), false);

                if (isValidEdit(removeLinkEdit, onlyAllowedEdits)) {
                    bestMotivation = motivation;
                    bestEditProposal = new LearningEditProposal(removeLinkEdit, motivation);
                }
            }
        }

        if (bestEditProposal != null) {
            lastRemovedEdits.add(bestEditProposal.getEdit());
        }

        return bestEditProposal;
    }

    private boolean isCandidateMotivation(PCEditMotivation motivation,
                                          PCEditMotivation bestMotivation,
                                          boolean onlyPositiveEdits) {
        if (motivation == null) {
            return false;
        }
        if (motivation.getScore() == ALREADY_DONE) {
            return false;
        }
        if (onlyPositiveEdits && motivation.getScore() <= pc.significanceLevel) {
            return false;
        }
        return bestMotivation == null || motivation.compareTo(bestMotivation) > 0;
    }

    private boolean isValidEdit(RemoveLinkEdit removeLinkEdit, boolean onlyAllowedEdits) {
        // A removal is blocked whatever its motivation, which changes as the tests go on,
        // and whichever of its two nodes it is seen from
        RemoveLinkEdit inverseEdit = new RemoveLinkEdit(pc.net(), removeLinkEdit.getVariableTo(),
                removeLinkEdit.getVariableFrom(), removeLinkEdit.isDirected());
        return !pc.isBlocked(removeLinkEdit) && !pc.isBlocked(inverseEdit)
                && !pc.alreadyConsidered(removeLinkEdit, lastRemovedEdits)
                && (!onlyAllowedEdits || pc.checkAllowed(removeLinkEdit));
    }
}
