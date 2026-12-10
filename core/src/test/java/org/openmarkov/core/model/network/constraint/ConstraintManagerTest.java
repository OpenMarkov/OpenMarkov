/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.openmarkov.core.model.network.type.MDPType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@link ConstraintManager} builds the constraints of a network type. These tests pin what the list must contain: no
 * repeated constraint and nothing the network type forbids; and the registry refuses what it cannot honour.
 *
 * @author Manuel Arias
 */
@TestInstance(TestInstance.Lifecycle.PER_METHOD)
public class ConstraintManagerTest {

	private static List<NetworkType> allNetworkTypes() {
		return NetworkTypeUtils.NETWORK_TYPES;
	}

	private static Map<Class<?>, Long> countByClass(List<PNConstraint> constraints) {
		return constraints.stream().collect(Collectors.groupingBy(PNConstraint::getClass, Collectors.counting()));
	}

	/**
	 * MDP re-declares as mandatory {@code NoCycle}, {@code NoSelfLoop} and {@code OnlyDirectedLinks},
	 * which already are mandatory by default, so its list came out with 21 entries of which 3 were
	 * repeated. Harmless further downstream — the network stores its constraints in a sorted set, which
	 * collapses them — but the list is what other callers read, and it was announcing a network with more
	 * rules than it has.
	 */
	@Test public void noNetworkTypeGetsTheSameConstraintTwice() {
		Map<String, List<String>> duplicatesByType = new HashMap<>();
		for (NetworkType type : allNetworkTypes()) {
			List<String> duplicates = countByClass(ConstraintManager.getUniqueInstance().buildConstraintList(type))
					.entrySet()
					.stream()
					.filter(entry -> entry.getValue() > 1)
					.map(entry -> entry.getKey().getSimpleName())
					.sorted()
					.toList();
			if (!duplicates.isEmpty()) {
				duplicatesByType.put(type.getClass().getSimpleName(), duplicates);
			}
		}
		Assertions.assertEquals(Map.of(), duplicatesByType, "Constraints repeated in the list of a network type");
	}

	/**
	 * A network type that forbids a constraint must not receive it. Nothing observed was breaking this,
	 * but the removal walked the list by position and deleted without stepping back, so it would have kept
	 * one copy of any repeated constraint.
	 */
	@Test public void aConstraintRegisteredTwiceIsRefused() {
		Assertions.assertThrows(IllegalStateException.class, () -> new ConstraintManager(List.of(
				ConstraintManager.kind("NoCycle", NoCycle.class, ConstraintBehavior.YES, NoCycle::new),
				ConstraintManager.kind("Cycle", NoCycle.class, ConstraintBehavior.NO, NoCycle::new))));
	}

	/** A name in network files belongs to a single constraint. */
	@Test public void aNameOfTwoConstraintsIsRefused() {
		Assertions.assertThrows(IllegalStateException.class, () -> new ConstraintManager(List.of(
				ConstraintManager.kind("NoCycle", NoCycle.class, ConstraintBehavior.YES, NoCycle::new),
				ConstraintManager.kind("NoCycle", NoSelfLoop.class, ConstraintBehavior.YES, NoSelfLoop::new))));
	}

	/**
	 * A network type that asks for a constraint the registry cannot create gets an error instead of a network without
	 * it. MDP asks for NoCycle, which this registry holds as a constraint that keeps data.
	 */
	@Test public void aNetworkTypeCannotAskForAConstraintThatKeepsData() {
		ConstraintManager manager = new ConstraintManager(List.of(ConstraintManager.builtByItsCaller("NoCycle", NoCycle.class)));
		Assertions.assertThrows(IllegalStateException.class,
				() -> manager.buildConstraintList(MDPType.getUniqueInstance()));
	}

	/** A constraint is created by its name in network files, or by the full name of its class, as older files have it. */
	@Test public void aConstraintIsCreatedByItsNameOrByItsOldName() {
		ConstraintManager manager = ConstraintManager.getUniqueInstance();
		Assertions.assertInstanceOf(NoCycle.class, manager.create("NoCycle").orElseThrow());
		Assertions.assertInstanceOf(NoCycle.class,
				manager.create("org.openmarkov.core.model.network.constraint.NoCycle").orElseThrow());
		Assertions.assertTrue(manager.create("Nocycle").isEmpty());
		Assertions.assertTrue(manager.create("MaxNumParents").isEmpty());
		Assertions.assertTrue(manager.create("org.openmarkov.core.model.network.constraint.MaxNumParents").isEmpty());
	}

	@Test public void aConstraintIsSavedByItsName() {
		Assertions.assertEquals("NoCycle", ConstraintManager.getUniqueInstance().nameOf(NoCycle.class));
	}

	@Test public void aConstraintForbiddenByTheNetworkTypeIsNotInItsList() {
		for (NetworkType type : allNetworkTypes()) {
			List<String> forbidden = type.getOverwrittenConstraints()
										 .entrySet()
										 .stream()
										 .filter(entry -> entry.getValue() == ConstraintBehavior.NO)
										 .map(entry -> entry.getKey().getSimpleName())
										 .toList();
			List<String> present = ConstraintManager.getUniqueInstance()
													.buildConstraintList(type)
													.stream()
													.map(constraint -> constraint.getClass().getSimpleName())
													.toList();
			List<String> survivors = forbidden.stream().filter(present::contains).sorted().toList();
			Assertions.assertEquals(List.of(), survivors,
					"Constraints forbidden by " + type.getClass().getSimpleName() + " that are in its list anyway");
		}
	}
}
