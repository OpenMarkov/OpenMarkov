/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.localize.StringDatabase;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.Window;

/**
 * Runs a long computation without leaving the application unresponsive: when it takes more than half a second, a
 * dialog shows how far it has got and lets the user stop it.
 *
 * @author Manuel Arias
 */
public final class LongTask {

    /** How long a computation may take before the dialog is shown. */
    static final int MILLISECONDS_BEFORE_SHOWING = 500;

    private static final int MILLISECONDS_BETWEEN_UPDATES = 200;

    /** The part of a stage that must be done before the time left is estimated. */
    private static final double LEAST_FRACTION_TO_ESTIMATE = 0.02;

    private LongTask() {
    }

    /** A computation that gives a value or fails with an exception of type {@code E}. */
    @FunctionalInterface
    public interface Work<T, E extends Exception> {
        T compute() throws E;
    }

    /**
     * Returns what {@code work} computes. On the event dispatch thread, with a screen, it is computed in another
     * thread while this one waits; otherwise it is computed in the calling thread, without dialog.
     *
     * @param owner    the window the dialog belongs to
     * @param title    the title of the dialog
     * @param progress how far the computation has got; the dialog reads it and uses it to ask the computation to stop
     * @throws E                                                       what {@code work} throws
     * @throws org.openmarkov.core.exception.InferenceStoppedException if the user stops the computation
     */
    public static <T, E extends Exception> T run(Window owner, String title, InferenceProgress progress,
                                                 Work<T, E> work) throws E {
        if (GraphicsEnvironment.isHeadless() || !SwingUtilities.isEventDispatchThread()) {
            return work.compute();
        }
        Object[] result = new Object[1];
        Throwable[] failure = new Throwable[1];
        Thread worker = new Thread(() -> {
            try {
                result[0] = work.compute();
            } catch (Throwable thrown) {
                failure[0] = thrown;
            }
        }, "long task");
        worker.start();
        try {
            worker.join(MILLISECONDS_BEFORE_SHOWING);
            if (worker.isAlive()) {
                showUntilItEnds(owner, title, worker, progress);
                worker.join();
            }
        } catch (InterruptedException e) {
            progress.stop();
            Thread.currentThread().interrupt();
        }
        return resultOrFailure(result[0], failure[0]);
    }

    @SuppressWarnings("unchecked")
    private static <T, E extends Exception> T resultOrFailure(Object result, Throwable failure) throws E {
        switch (failure) {
            case RuntimeException unchecked -> throw unchecked;
            case Error error -> throw error;
            case null -> {
                return (T) result;
            }
            default -> throw (E) failure;
        }
    }

    /** Shows the dialog and returns when the computation ends, by itself or because the user stops it. */
    private static void showUntilItEnds(Window owner, String title, Thread worker, InferenceProgress progress) {
        StringDatabase texts = StringDatabase.getUniqueInstance();
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setName("longTaskDialog");
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JLabel stage = new JLabel(textOf(progress.getStage(), texts));
        JProgressBar bar = new JProgressBar(0, 100);
        showInTheBar(bar, progress);
        JButton stop = new JButton(texts.getString("LongTask.Stop"));
        stop.setName("stopLongTaskButton");
        stop.addActionListener(_ -> {
            progress.stop();
            stop.setEnabled(false);
            stage.setText(texts.getString("LongTask.Stopping"));
        });
        JLabel timeLeft = new JLabel(" ");
        timeLeft.setName("timeLeftLabel");
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(stage, BorderLayout.NORTH);
        content.add(bar, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.add(timeLeft, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.add(stop);
        south.add(buttons, BorderLayout.SOUTH);
        content.add(south, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.setSize(420, 175);
        dialog.setLocationRelativeTo(owner);
        Timer timer = new Timer(MILLISECONDS_BETWEEN_UPDATES, _ -> {
            if (!worker.isAlive()) {
                dialog.dispose();
                return;
            }
            showInTheBar(bar, progress);
            timeLeft.setText(textOfTheTimeLeft(progress, texts));
            if (stop.isEnabled()) {
                stage.setText(textOf(progress.getStage(), texts));
            }
        });
        timer.start();
        try {
            dialog.setVisible(true);
        } finally {
            timer.stop();
        }
    }

    /** Shows the percentage done or, in a stage whose length is not known, that the computation goes on. */
    private static void showInTheBar(JProgressBar bar, InferenceProgress progress) {
        boolean lengthKnown = progress.getStage().isLengthKnown();
        bar.setIndeterminate(!lengthKnown);
        bar.setStringPainted(lengthKnown);
        bar.setValue((int) Math.round(100 * progress.getFraction()));
    }

    /**
     * @return the seconds left of a stage of which {@code fraction} has been done in {@code milliseconds}, or -1
     * while too little has been done to tell
     */
    static long secondsLeft(long milliseconds, double fraction) {
        if (fraction < LEAST_FRACTION_TO_ESTIMATE || fraction >= 1) {
            return -1;
        }
        return Math.round(milliseconds / 1000.0 * (1 - fraction) / fraction);
    }

    /** The time left is given only for the stages whose progress is measured by the work done. */
    private static String textOfTheTimeLeft(InferenceProgress progress, StringDatabase texts) {
        InferenceProgress.Stage stage = progress.getStage();
        boolean measuredByTheWork = stage != InferenceProgress.Stage.PROPAGATION
                && stage.isLengthKnown()
                && (stage != InferenceProgress.Stage.OPTIMAL_STRATEGY || progress.isFollowed());
        long seconds = measuredByTheWork
                ? secondsLeft(progress.getMillisecondsInTheStage(), progress.getFraction()) : -1;
        if (seconds < 0) {
            return " ";
        }
        return seconds < 90
                ? texts.getString("LongTask.SecondsLeft").replace("~", String.valueOf(seconds))
                : texts.getString("LongTask.MinutesLeft").replace("~", String.valueOf(Math.round(seconds / 60.0)));
    }

    private static String textOf(InferenceProgress.Stage stage, StringDatabase texts) {
        return texts.getString(switch (stage) {
            case OPTIMAL_STRATEGY -> "LongTask.OptimalStrategy";
            case PROPAGATION -> "LongTask.Propagation";
            case SIMULATIONS -> "LongTask.Simulations";
            case PARAMETERS -> "LongTask.Parameters";
            case LEARNING -> "LongTask.Learning";
            case DECISION_TREE -> "LongTask.DecisionTree";
        });
    }
}
