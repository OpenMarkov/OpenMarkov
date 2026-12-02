/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

/**
 * Listener notified when a {@link PotentialPanel} shows or hides part of its content, which changes the size it
 * needs.
 */
public interface PanelResizeEventListener {

	/**
	 * Called when the panel notifies a change of the size it needs.
	 *
	 * @param event the event with the panel and its current size
	 */
	void panelSizeChanged(PanelResizeEvent event);
}
