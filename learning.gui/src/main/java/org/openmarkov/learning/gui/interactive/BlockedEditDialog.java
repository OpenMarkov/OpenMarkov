/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.gui.interactive;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.util.LearningEditProposal;

import java.awt.Dimension;
import java.util.List;

/**
 * Dialog that lists the edits the user has blocked during interactive learning and lets the user
 * unblock the selected one, so that the algorithm may propose it again.
 *
 * @author Inigo
 */
@SuppressWarnings("serial") public class BlockedEditDialog extends javax.swing.JDialog {

    private javax.swing.JScrollPane jScrollPane1;
    private final javax.swing.JButton btnUnblockEdit = new javax.swing.JButton();
    private final EditProposalTable editionsTable;
	private final InteractiveLearningDialog parent;

	/**
	 * Creates the dialog; {@code parent} is told when the user unblocks an edit.
	 */
	public BlockedEditDialog(InteractiveLearningDialog parent, boolean modal, LearningManager learningManager) {
		super(parent, modal);
		this.parent = parent;
		editionsTable = new EditProposalTable(learningManager);
		initComponents();
		jScrollPane1.setViewportView(editionsTable);
	}

	/**
	 * This method is called from within the constructor to
	 * initialize the form.
	 */
	// <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
	private void initComponents() {

        // Variables declaration - do not modify//GEN-BEGIN:variables
		jScrollPane1 = new javax.swing.JScrollPane();
        javax.swing.JTable jTable1 = new javax.swing.JTable();

		setResizable(true);
		setMinimumSize(new Dimension(400, 200));

		setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
		setTitle(StringDatabase.getUniqueInstance().getString("Learning.Interactive.BlockedEdits"));
		addWindowListener(new java.awt.event.WindowAdapter() {
			@Override public void windowClosing(java.awt.event.WindowEvent evt) {
				formWindowClosing(evt);
			}
		});

		btnUnblockEdit.setText(StringDatabase.getUniqueInstance().getString("Learning.Interactive.UnblockEdit"));
		btnUnblockEdit.setEnabled(false);
		btnUnblockEdit.addActionListener(new java.awt.event.ActionListener() {
			@Override public void actionPerformed(java.awt.event.ActionEvent evt) {
				btnUnblockEditActionPerformed(evt);
			}
		});

		jTable1.setModel(new javax.swing.table.DefaultTableModel(
				new Object[][] { { null, null, null, null }, { null, null, null, null }, { null, null, null, null },
						{ null, null, null, null } }, new String[] { "Title 1", "Title 2", "Title 3", "Title 4" }));
		jScrollPane1.setViewportView(jTable1);

		javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
		getContentPane().setLayout(layout);
		layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(
				layout.createSequentialGroup().addGroup(
						layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(
								layout.createSequentialGroup().addContainerGap()
										.addComponent(jScrollPane1, 300, 370, Short.MAX_VALUE).addContainerGap())
								.addGroup(layout.createSequentialGroup()
										.addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED,
												javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
										.addComponent(btnUnblockEdit)
										.addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED,
												javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
						.addContainerGap()));
		layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(
				layout.createSequentialGroup().addContainerGap().addComponent(jScrollPane1, 50, 100, Short.MAX_VALUE)
						.addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
						.addComponent(btnUnblockEdit).addContainerGap()));

		pack();
	}// </editor-fold>//GEN-END:initComponents

	/** Shows {@code blockedEditions} in the table, in place of the edits shown before. */
	public void fill(List<LearningEditProposal> blockedEditions) {
		editionsTable.fill(blockedEditions);
		btnUnblockEdit.setEnabled(!blockedEditions.isEmpty());
	}
	// End of variables declaration//GEN-END:variables

	private void btnUnblockEditActionPerformed(java.awt.event.ActionEvent evt) {
		parent.editionUnblocked(editionsTable.getSelectedEditProposal());
	}

	private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
	}//GEN-LAST:event_formWindowClosing
}
