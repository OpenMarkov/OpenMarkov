/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.action.base.PNEdit;

/**
 * Edit that changes the comment of the network and whether that comment is shown when the network is opened.
 *
 * @author Miguel Palacios
 * @version 1.0
 */
@SuppressWarnings("serial") public class NetworkCommentEdit extends PNEdit {
    
    private final String currentComment;
	private final String newComment;
	private final boolean showCommentWhenOpening;

	public NetworkCommentEdit(ProbNet probNet, String newComment, boolean showCommentWhenOpening) {
		super(probNet);
		this.newComment = newComment;
		this.currentComment = probNet.getComment();
		this.showCommentWhenOpening = showCommentWhenOpening;
	}
	
	@Override protected void doEdit() {
		probNet.setComment(newComment);
		probNet.setShowCommentWhenOpening(showCommentWhenOpening);
	}
    
}

