/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window.edition;

/**
 * The clipboard of the network editors: it keeps the last content copied or cut.
 *
 * @author jmendoza
 * @version 1.0
 */
public class EditorPanelClipboardAssistant {
	private SelectedContent content = null;
    
    /**
	 * Keeps {@code copiedContent}, not a copy of it, as the content of the clipboard.
	 *
	 * @param copiedContent selected content to copy to the clipboard.
	 */
	public void copyToClipboard(SelectedContent copiedContent) {
		this.content = copiedContent;
	}

	/**
	 * Returns a copy, with lists of its own, of the content of the clipboard. There must be one (see
	 * {@link #isThereDataStored()}); otherwise it throws {@link NullPointerException}.
	 */
	public SelectedContent paste() {
		return new SelectedContent(this.content);
	}

	/**
	 * This method says if there is data stored in the clipboard.
	 *
	 * @return true if there is data stored in the clipboard; otherwise, false.
	 */
	public boolean isThereDataStored() {
		return content != null;
	}
}
