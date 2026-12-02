/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.menutoolbar.common;

/**
 * A menu or toolbar that shows the zoom of the network panel.
 *
 * @author jmendoza
 */
public interface ZoomMenuToolBar {

	/**
	 * Sets the zoom level displayed in the corresponding field.
	 *
	 * @param value the zoom factor (e.g. 1.0 = 100%)
	 */
    void setZoom(double value);
}
