/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.gui;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.learning.algorithm.em.EMAlgorithm;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.algorithm.naivebayes.NaiveBayesAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.fanb.ForestAugmentedNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.snb.SelectiveNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.spnb.SuperParentNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.treeaugmentednb.TreeAugmentedNBAlgorithm;
import org.openmarkov.learning.algorithm.pc.PCAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.algorithm.em.gui.EMParametersDialog;
import org.openmarkov.learning.algorithm.hillclimbing.gui.HillClimbingParametersDialog;
import org.openmarkov.learning.algorithm.naivebayes.gui.NaiveBayesParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.fanb.gui.ForestAugmentedNBParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.kdb.gui.KDBParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.snb.gui.SelectiveNBParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.spnb.gui.SuperParentNaiveBayesParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.treeaugmentednb.gui.TreeAugmentedNBParametersDialog;
import org.openmarkov.learning.algorithm.pc.gui.PCParametersDialog;

import javax.swing.JFrame;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Registry of the dialogs that edit the parameters of the learning algorithms: for each algorithm, its dialog and how
 * to create it. A new dialog is added to {@link #DIALOGS}: the program does not search for dialogs, it knows only
 * those in that list. A test fails if a dialog of the program is missing from it.
 */
public class AlgorithmConfigurationManager {

    /** A dialog: the algorithm whose parameters it edits, its class and how to create it, modal, for an owner. */
    public record DialogKind(Class<? extends LearningAlgorithm> algorithm,
                             Class<? extends AlgorithmParametersDialog<?>> type,
                             Function<JFrame, AlgorithmParametersDialog<?>> creator) {
    }

    private static DialogKind dialog(Class<? extends LearningAlgorithm> algorithm,
                                     Class<? extends AlgorithmParametersDialog<?>> type,
                                     Function<JFrame, AlgorithmParametersDialog<?>> creator) {
        return new DialogKind(algorithm, type, creator);
    }

    /** Every dialog. */
    public static final List<DialogKind> DIALOGS = List.of(
            dialog(EMAlgorithm.class, EMParametersDialog.class,
                   owner -> new EMParametersDialog(owner, true)),
            dialog(ForestAugmentedNBAlgorithm.class, ForestAugmentedNBParametersDialog.class,
                   owner -> new ForestAugmentedNBParametersDialog(owner, true)),
            dialog(HillClimbingAlgorithm.class, HillClimbingParametersDialog.class,
                   owner -> new HillClimbingParametersDialog(owner, true)),
            dialog(KDBAlgorithm.class, KDBParametersDialog.class,
                   owner -> new KDBParametersDialog(owner, true)),
            dialog(NaiveBayesAlgorithm.class, NaiveBayesParametersDialog.class,
                   owner -> new NaiveBayesParametersDialog(owner, true)),
            dialog(PCAlgorithm.class, PCParametersDialog.class,
                   owner -> new PCParametersDialog(owner, true)),
            dialog(SelectiveNBAlgorithm.class, SelectiveNBParametersDialog.class,
                   owner -> new SelectiveNBParametersDialog(owner, true)),
            dialog(SuperParentNBAlgorithm.class, SuperParentNaiveBayesParametersDialog.class,
                   owner -> new SuperParentNaiveBayesParametersDialog(owner, true)),
            dialog(TreeAugmentedNBAlgorithm.class, TreeAugmentedNBParametersDialog.class,
                   owner -> new TreeAugmentedNBParametersDialog(owner, true))
    );

    private static final Map<Class<? extends LearningAlgorithm>, DialogKind> DIALOGS_BY_ALGORITHM = byAlgorithm(DIALOGS);

    private final JFrame parent;

    /** Creates a manager that creates the dialogs as modal dialogs of {@code parent}. */
    public AlgorithmConfigurationManager(JFrame parent) {
        this.parent = parent;
    }

    /**
     * Maps each algorithm to its dialog.
     *
     * @throws IllegalStateException if two dialogs edit the parameters of the same algorithm
     */
    static Map<Class<? extends LearningAlgorithm>, DialogKind> byAlgorithm(List<DialogKind> dialogs) {
        Map<Class<? extends LearningAlgorithm>, DialogKind> byAlgorithm = new HashMap<>();
        for (DialogKind dialog : dialogs) {
            DialogKind other = byAlgorithm.putIfAbsent(dialog.algorithm(), dialog);
            if (other != null) {
                throw new IllegalStateException("The dialogs " + other.type().getName() + " and "
                                                + dialog.type().getName() + " edit the parameters of the same algorithm, "
                                                + dialog.algorithm().getName());
            }
        }
        return byAlgorithm;
    }

    /** Creates the dialog of the parameters of {@code algorithmClass}, or returns {@code null} if it has none. */
    public final @Nullable AlgorithmParametersDialog<?> instanciateForAlgorithm(
            Class<? extends LearningAlgorithm> algorithmClass) {
        DialogKind dialog = DIALOGS_BY_ALGORITHM.get(algorithmClass);
        return dialog == null ? null : dialog.creator().apply(this.parent);
    }
}
