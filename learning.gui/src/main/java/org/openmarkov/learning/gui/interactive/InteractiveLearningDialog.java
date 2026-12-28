/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.gui.interactive;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.java.swing.ComponentUtilities;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.gui.interactive.EditProposalTable.EditSelectionListener;
import org.openmarkov.learning.gui.interactive.EditProposalTable.EditionEvent;

import javax.swing.GroupLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.LayoutStyle;
import javax.swing.WindowConstants;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Dialog for interactive (step-by-step) structure learning. Lists the best edits the learning algorithm
 * proposes for the learned network and lets the user apply the selected one (also by double-clicking it),
 * block it, undo and redo, show the blocked edits, move to the next phase of the algorithm, or let the
 * algorithm finish on its own.
 *
 * @author Inigo
 */
public class InteractiveLearningDialog extends JDialog
        implements EditSelectionListener, PNEditListener {
    
    /** Maximum number of proposed edits listed in the table. */
    public static final int SHOWING_EDIT_NUM = 50;
    protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private JButton btnBlockEdit;
    private JButton btnEdit;
    private JButton btnNextPhase;
    private JButton btnRedo;
    private JButton btnRun;
    private JButton btnShowBlocked;
    private JButton btnUndo;
    private JCheckBox chkOnlyAllowedEdits;
    private JCheckBox chkOnlyPositiveEdits;
    private JScrollPane jScrollPane1;
    private JTable jTable1;
    private JLabel lblScore;
    private final EditProposalTable editionsTable;
    private final LearningManager learningManager;
    private final NetworkEditorPanel networkPanel;
    private boolean onlyAllowed = true, onlyPositive = true;
    private final BlockedEditDialog blockedEditDialog;
    
    /**
     * Creates the dialog for the learning of {@code learningManager}: turns on undo in the learned network
     * and, until the dialog is closed, follows its edits and refuses those that add or remove a node. The dialog closes when the network of {@code networkPanel}
     * is closed.
     *
     * @param proposals the edits that the algorithm proposes for the network as it is (see {@link #findProposals})
     */
    public InteractiveLearningDialog(JFrame parent, boolean modal, LearningManager learningManager,
                                     NetworkEditorPanel networkPanel, List<LearningEditProposal> proposals) {
        super(parent, modal);
        this.learningManager = learningManager;
        this.networkPanel = networkPanel;
        this.learningManager.keepItsNodes();
        this.learningManager.getLearnedNet().getPNESupport().setWithUndo(true);
        this.learningManager.getLearnedNet().getPNESupport().addListener(this);
        editionsTable = new EditProposalTable(learningManager);
        editionsTable.addEditSelectionListener(this);
        initComponents();
        jScrollPane1.setViewportView(editionsTable);
        showProposals(proposals);
        this.blockedEditDialog = new BlockedEditDialog(this, false, learningManager);
        ComponentUtilities
                .findComponents(this, JButton.class, _ -> true)
                .forEach(jButton -> jButton.setRequestFocusEnabled(false));
        networkPanel.onNetworkClose(np->{
            this.blockedEditDialog.setVisible(false);
            this.blockedEditDialog.dispose();
            this.setVisible(false);
            this.dispose();
        });
    }
    
    @Override public void requestFocus() {
        super.requestFocus();
        this.editionsTable.requestFocus();
    }
    
    /**
     * This method is called from within the constructor to
     * initialize the form.
     */
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        
        btnEdit = new JButton();
        btnUndo = new JButton();
        chkOnlyAllowedEdits = new JCheckBox();
        chkOnlyPositiveEdits = new JCheckBox();
        jScrollPane1 = new JScrollPane();
        jTable1 = new JTable();
        btnRedo = new JButton();
        btnBlockEdit = new JButton();
        btnShowBlocked = new JButton();
        lblScore = new JLabel();
        btnRun = new JButton();
        btnNextPhase = new JButton();
        
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setTitle(stringDatabase.getString("Learning.Interactive.Title"));
        setResizable(true);
        setMinimumSize(new Dimension(650, 200));
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent evt) {
                formWindowClosing(evt);
            }
        });
        
        btnEdit.setText(stringDatabase.getString("Learning.Interactive.ApplyEdit"));
        btnEdit.setMnemonic(KeyEvent.VK_A);
        btnEdit.addActionListener(evt -> {
            try {
                btnEditActionPerformed(evt);
            } catch (DoEditException | IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                     NonProjectablePotentialException | NotEvaluableNetworkException.NotApplicableNetwork |
                     CannotNormalizePotentialException | ConstraintViolatedException e) {
                throw new UnrecoverableException(e);
            }
        });
        
        btnUndo.setText(stringDatabase.getString("Learning.Interactive.Undo"));
        btnUndo.setMnemonic(KeyEvent.VK_D);
        btnUndo.setEnabled(false);
        btnUndo.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent evt) {
                btnUndoActionPerformed(evt);
            }
        });
        
        chkOnlyAllowedEdits.setSelected(true);
        chkOnlyAllowedEdits.setText(stringDatabase.getString("Learning.Interactive.OnlyAllowedEdits"));
        chkOnlyAllowedEdits.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent evt) {
                chkOnlyAllowedEditsStateChanged(evt);
            }
        });
        
        chkOnlyPositiveEdits.setSelected(true);
        chkOnlyPositiveEdits.setText(stringDatabase.getString("Learning.Interactive.OnlyPositiveEdits"));
        chkOnlyPositiveEdits.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent evt) {
                chkOnlyPositiveEditsStateChanged(evt);
            }
        });
        
        jTable1.setModel(new DefaultTableModel(
                new Object[][]{{null, null, null, null}, {null, null, null, null}, {null, null, null, null},
                        {null, null, null, null}}, new String[]{"Title 1", "Title 2", "Title 3", "Title 4"}));
        jScrollPane1.setViewportView(jTable1);
        
        btnRedo.setText(stringDatabase.getString("Learning.Interactive.Redo"));
        btnRedo.setMnemonic(KeyEvent.VK_R);
        btnRedo.setEnabled(false);
        btnRedo.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent evt) {
                btnRedoActionPerformed(evt);
            }
        });
        
        btnBlockEdit.setText(stringDatabase.getString("Learning.Interactive.BlockEdit"));
        btnBlockEdit.setMnemonic(KeyEvent.VK_B);
        btnBlockEdit.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent evt) {
                btnBlockEditActionPerformed(evt);
            }
        });
        
        btnShowBlocked.setText(stringDatabase.getString("Learning.Interactive.ShowBlocked"));
        btnShowBlocked.setMnemonic(KeyEvent.VK_M);
        btnShowBlocked.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent evt) {
                btnShowBlockedActionPerformed(evt);
            }
        });
        
        lblScore.setText(stringDatabase.getString("Learning.Interactive.Score") + ": ");
        lblScore.setVisible(false);
        
        btnRun.setText(stringDatabase.getString("Learning.Interactive.Run"));
        btnRun.setMnemonic(KeyEvent.VK_E);
        btnRun.addActionListener(this::btnRunActionPerformed);
        btnRun.setToolTipText(stringDatabase.getString("Learning.Interactive.Run.ToolTip"));
        
        btnNextPhase.setText(stringDatabase.getString("Learning.Interactive.NextPhase"));
        btnNextPhase.setMnemonic(KeyEvent.VK_S);
        btnNextPhase.setToolTipText("");
        btnNextPhase.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent evt) {
                btnNextPhaseActionPerformed(evt);
            }
        });
        
        btnNextPhase.setToolTipText(stringDatabase.getString("Learning.Interactive.NextPhase.ToolTip"));
        
        GroupLayout layout = new GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
                layout.createSequentialGroup().addContainerGap().addGroup(
                              layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                    .addComponent(jScrollPane1, 300, 500, Short.MAX_VALUE).addGroup(
                                            layout.createSequentialGroup()
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED,
                                                                   GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                  .addComponent(btnEdit)
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED,
                                                                   GroupLayout.DEFAULT_SIZE,
                                                                   GroupLayout.DEFAULT_SIZE).addComponent(btnUndo)
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED,
                                                                   GroupLayout.DEFAULT_SIZE,
                                                                   GroupLayout.DEFAULT_SIZE).addComponent(btnRedo)
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED,
                                                                   GroupLayout.DEFAULT_SIZE,
                                                                   GroupLayout.DEFAULT_SIZE).addComponent(btnNextPhase)
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED,
                                                                   GroupLayout.DEFAULT_SIZE,
                                                                   GroupLayout.DEFAULT_SIZE).addComponent(btnRun)
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED,
                                                                   GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                      .addGap(18, 18, 18).addGroup(
                              layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                    .addComponent(lblScore).addGroup(
                                            layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                                  .addComponent(btnBlockEdit, GroupLayout.Alignment.TRAILING,
                                                                GroupLayout.DEFAULT_SIZE,
                                                                GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                  .addComponent(btnShowBlocked, GroupLayout.Alignment.TRAILING))
                                    .addComponent(chkOnlyPositiveEdits).addComponent(chkOnlyAllowedEdits))
                      .addContainerGap()));
        layout.setVerticalGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
                layout.createSequentialGroup().addContainerGap().addGroup(
                              layout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
                                            layout.createSequentialGroup().addComponent(chkOnlyAllowedEdits)
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                  .addComponent(chkOnlyPositiveEdits)
                                                  .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                  .addComponent(btnBlockEdit).addGap(8, 8, 8).addComponent(btnShowBlocked))
                                    .addComponent(jScrollPane1, 50, 155, Short.MAX_VALUE))
                      .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED).addGroup(
                              layout.createParallelGroup(GroupLayout.Alignment.LEADING).addComponent(lblScore)
                                    .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                    .addComponent(btnEdit).addComponent(btnUndo).addComponent(btnRedo)
                                                    .addComponent(btnRun).addComponent(btnNextPhase))).addContainerGap()));
        
        pack();
    }// </editor-fold>//GEN-END:initComponents
    
    private void btnEditActionPerformed(ActionEvent evt) throws DoEditException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, CannotNormalizePotentialException, ConstraintViolatedException {
        applySelected(); // applySelected() already calls updateUI() internally
    }
    
    private void btnUndoActionPerformed(ActionEvent evt) {//GEN-FIRST:event_btnEditActionPerformed
        this.dontUpdateUIOnThisEdit = learningManager.getLearnedNet()
                                                     .getPNESupport()
                                                     .getCurrentEditHistory()
                                                     .nextEditToUndo();
        learningManager.getLearnedNet().getPNESupport().undo();
        this.dontUpdateUIOnThisEdit = null;
        updateUI();
    }//GEN-LAST:event_btnEditActionPerformed
    
    private void chkOnlyAllowedEditsStateChanged(
            ChangeEvent evt) {//GEN-FIRST:event_chkOnlyAllowedEditsStateChanged
        if (onlyAllowed != chkOnlyAllowedEdits.isSelected()) {
            onlyAllowed = chkOnlyAllowedEdits.isSelected();
            updateUI();
        }
    }//GEN-LAST:event_chkOnlyAllowedEditsStateChanged
    
    private void chkOnlyPositiveEditsStateChanged(
            ChangeEvent evt) {//GEN-FIRST:event_chkOnlyPositiveEditsStateChanged
        if (onlyPositive != chkOnlyPositiveEdits.isSelected()) {
            onlyPositive = chkOnlyPositiveEdits.isSelected();
            updateUI();
        }
    }//GEN-LAST:event_chkOnlyPositiveEditsStateChanged
    
    private void formWindowClosing(WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
    }//GEN-LAST:event_formWindowClosing
    
    private void btnRedoActionPerformed(ActionEvent evt) {//GEN-FIRST:event_btnRedoActionPerformed
        this.dontUpdateUIOnThisEdit = learningManager.getLearnedNet()
                                                     .getPNESupport()
                                                     .getCurrentEditHistory()
                                                     .nextEditToRedo();
        learningManager.getLearnedNet().getPNESupport().redo();
        this.dontUpdateUIOnThisEdit = null;
        updateUI();
    }//GEN-LAST:event_btnRedoActionPerformed
    
    private void btnBlockEditActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_btnBlockEditActionPerformed
        if (editionsTable.getSelectedEdit() != null) {
            learningManager.getLearningAlgorithm().blockEdit(editionsTable.getSelectedEditProposal());
            updateUI();
        }
    }//GEN-LAST:event_btnBlockEditActionPerformed
    
    private void btnShowBlockedActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_btnShowBlockedActionPerformed
        blockedEditDialog.setLocation(this.getX() + this.getWidth() - blockedEditDialog.getWidth(),
                                      this.getY() + this.getHeight());
        blockedEditDialog.setVisible(true);
        updateUI();
    }//GEN-LAST:event_btnShowBlockedActionPerformed
    
    private void btnRunActionPerformed(ActionEvent evt) {//GEN-FIRST:event_btnRunActionPerformed
        boolean stopped = false;
        try {
            runInAnotherThread(() -> {
                learningManager.learnFromTheCurrentState();
                return null;
            });
        } catch (InferenceStoppedException e) {
            stopped = true;
            throw e;
        } finally {
            if (!stopped) {
                dispose();
            }
        }
    }//GEN-LAST:event_btnRunActionPerformed
    
    private void btnNextPhaseActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_btnNextPhaseActionPerformed
        showProposals(runInAnotherThread(() -> {
            learningManager.getLearningAlgorithm().runTillNextPhase();
            learningManager.runParametricLearning();
            return findProposals(learningManager, onlyAllowed, onlyPositive);
        }));
    }//GEN-LAST:event_btnNextPhaseActionPerformed
    
    /**
     * Runs a step of the learning while a window lets the user stop it, which puts everything back as it was before
     * the step. Meanwhile, neither this dialog nor the tab of the network follows its edits.
     */
    private <T> T runInAnotherThread(LearningManager.Step<T> step) {
        PNESupport edits = learningManager.getLearnedNet().getPNESupport();
        InferenceProgress progress = new InferenceProgress();
        progress.start(InferenceProgress.Stage.LEARNING);
        edits.removeListener(this);
        try {
            return networkPanel.<T, Exception>runChangingTheNetwork(
                    this, getTitle(), progress, () -> learningManager.runOrGoBack(progress, step));
        } catch (RuntimeException failure) {
            throw failure;
        } catch (Exception failure) {
            throw new UnrecoverableException(failure);
        } finally {
            edits.addListener(this);
        }
    }
    
    /** Closes the dialog and ends the learning: the dialog no longer follows the edits of the learned network. */
    @Override public void dispose() {
        learningManager.getLearnedNet().getPNESupport().removeListener(this);
        learningManager.endLearning();
        super.dispose();
    }
    
    @Override
    public void editionPerformed(EditionEvent editionEvent) throws DoEditException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, CannotNormalizePotentialException, ConstraintViolatedException {
        applySelected();
    }
    // End of variables declaration//GEN-END:variables
    
    /** Unblocks {@code edit}, so that the algorithm may propose it again, and refreshes the dialog. */
    public void editionUnblocked(LearningEditProposal edit) {
        learningManager.getLearningAlgorithm().unblockEdit(edit);
        updateUI();
    }
    
    private void applySelected() throws DoEditException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, CannotNormalizePotentialException, ConstraintViolatedException {
        if (editionsTable.getSelectedEdit() != null) {
            dontUpdateUIOnThisEdit = editionsTable.getSelectedEdit();
            learningManager.applyEdit(editionsTable.getSelectedEdit());
            dontUpdateUIOnThisEdit = null;
            updateUI();
        }
    }
    
    private @Nullable PNEdit dontUpdateUIOnThisEdit = null;
    
    /**
     * Refreshes the proposed and the blocked edits and the undo and redo buttons. When the algorithm proposes no
     * edit, sets the type of the learned network to Bayesian network.
     */
    public void updateUI() {
        showProposals(findProposals(learningManager, onlyAllowed, onlyPositive));
    }
    
    @Override public void afterEditExecutes(@UnknownNullability PNEdit edit) {
        if (dontUpdateUIOnThisEdit != edit) {
            updateUI();
        }
    }
    
    @Override public void afterUndoingEdit(PNEdit edit) {
        if (dontUpdateUIOnThisEdit != edit) {
            updateUI();
        }
    }
    
    @Override public void afterRedoingEdit(PNEdit edit) {
        if (dontUpdateUIOnThisEdit != edit) {
            updateUI();
        }
    }
    
    /** Returns the edits that the algorithm proposes for the network as it is, up to {@link #SHOWING_EDIT_NUM}. */
    public static List<LearningEditProposal> findProposals(LearningManager learningManager, boolean onlyAllowed,
                                                           boolean onlyPositive) {
        List<LearningEditProposal> proposals = new ArrayList<>();
        LearningEditProposal bestEdition = learningManager.getLearningAlgorithm().getBestEdit(onlyAllowed, onlyPositive);
        while (proposals.size() < SHOWING_EDIT_NUM && bestEdition != null) {
            proposals.add(bestEdition);
            bestEdition = learningManager.getLearningAlgorithm().getNextEdit(onlyAllowed, onlyPositive);
        }
        return proposals;
    }
    
    private void showProposals(List<LearningEditProposal> showableEditProposals) {
        editionsTable.fill(showableEditProposals);
        if (showableEditProposals.isEmpty()) {
            try {
                learningManager.getLearnedNet().setNetworkType(BayesianNetworkType.getUniqueInstance());
            } catch (ConstraintViolatedException e) {
                throw new UnreachableException(e);
            }
        }
        if (blockedEditDialog != null) {
            blockedEditDialog.fill(new ArrayList<>(learningManager.getLearningAlgorithm().getBlockedEdits()));
        }
        var isFinished = showableEditProposals.isEmpty();
        btnNextPhase.setEnabled(!isFinished);
        btnEdit.setEnabled(!isFinished);
        btnBlockEdit.setEnabled(!isFinished);
        btnRedo.setEnabled(learningManager.getLearnedNet().getPNESupport().getCanRedo());
        btnUndo.setEnabled(learningManager.getLearnedNet().getPNESupport().getCanUndo());
    }
}
