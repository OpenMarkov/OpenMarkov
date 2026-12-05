/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Dialogs and panels to edit the properties of a network, and dialogs about its decision criteria and its optimal
 * strategy.
 *
 * <p>{@link NetworkPropertiesDialog} is the entry point: its tabs are the panels of this package (definition,
 * variables, decision criteria, agents, temporal options and other properties), and the changes made in them are
 * applied to the network as edits. {@link StandardCriteriaDialog} replaces the decision criteria of the network by a
 * standard set, and {@link OptimalStrategyDialog} shows an optimal strategy as a tree.
 */
package org.openmarkov.gui.dialog.network;
