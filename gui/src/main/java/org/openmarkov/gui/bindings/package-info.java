/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Input bindings: the combinations of keys, mouse clicks and mouse wheel turns bound to the actions of the interface,
 * the commands that run those actions, and the panels where the user changes the combinations.
 *
 * <p>A {@link BindingCommandReactor} passes each key and mouse event of a component to its
 * {@link BindingCommandGroup}s in order, and a command runs its action when its {@link Binding}s meet its
 * {@link Binding.MeetCondition}. The {@link InputCombination} of each binding decides it by comparing what
 * {@link org.openmarkov.gui.inputTracing.InputTracer} says was held before and after the event. The diagram follows
 * one event through the commands of the network editor.
 *
 * <p><img src="doc-files/input-to-command.png" alt="Sequence diagram of how a key or mouse event runs a command"
 *         style="max-width:100%">
 */
package org.openmarkov.gui.bindings;
