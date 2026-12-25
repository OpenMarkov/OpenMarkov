/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Window;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks where a {@link LongTask} computes, that its failures come out as they are, and that its dialog appears only
 * when the computation takes long and stops it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@Timeout(value = 1, unit = TimeUnit.MINUTES)
class ALongTaskShowsItsProgressAndCanBeStoppedTest {

    private static final String SCREEN = "java.awt.GraphicsEnvironment#isHeadless";

    @Test void outsideTheWindowThreadItIsComputedInTheCallingThread() {
        Thread[] computing = new Thread[1];
        int result = LongTask.run(null, "title", new InferenceProgress(), () -> {
            computing[0] = Thread.currentThread();
            return 7;
        });
        assertEquals(7, result);
        assertSame(Thread.currentThread(), computing[0]);
    }

    @Test @DisabledIf(value = SCREEN, disabledReason = "The dialog needs a screen")
    void aShortComputationRunsInAnotherThreadAndShowsNoDialog() throws Exception {
        Thread[] computing = new Thread[1];
        AtomicBoolean dialogSeen = new AtomicBoolean();
        Object outcome = onTheWindowThread(dialogSeen, false, new InferenceProgress(), () -> {
            computing[0] = Thread.currentThread();
            return "done";
        });
        assertEquals("done", outcome);
        assertFalse(dialogSeen.get(), "the dialog was shown");
        AtomicReference<Thread> windowThread = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> windowThread.set(Thread.currentThread()));
        assertNotSame(windowThread.get(), computing[0]);
    }

    @Test @DisabledIf(value = SCREEN, disabledReason = "The dialog needs a screen")
    void aCheckedFailureComesOutAsItIs() throws Exception {
        IOException failure = new IOException("the file is not there");
        Object outcome = onTheWindowThread(new AtomicBoolean(), false, new InferenceProgress(), () -> {
            throw failure;
        });
        assertSame(failure, outcome);
    }

    @Test @DisabledIf(value = SCREEN, disabledReason = "The dialog needs a screen")
    void aLongComputationShowsTheDialogAndStopStopsIt() throws Exception {
        InferenceProgress progress = new InferenceProgress();
        AtomicBoolean dialogSeen = new AtomicBoolean();
        Object outcome = onTheWindowThread(dialogSeen, true, progress, () -> {
            while (true) {
                progress.checkNotStopped();
                Thread.sleep(20);
            }
        });
        assertTrue(dialogSeen.get(), "the dialog was not shown");
        assertInstanceOf(InferenceStoppedException.class, outcome);
    }

    @Test @DisabledIf(value = SCREEN, disabledReason = "The dialog needs a screen")
    void aLearningShowsNoPercentage() throws Exception {
        InferenceProgress progress = new InferenceProgress();
        AtomicBoolean percentageShown = new AtomicBoolean(true);
        AtomicBoolean moving = new AtomicBoolean();
        SwingUtilities.invokeAndWait(() -> {
            Timer watcher = new Timer(100, _ -> {
                for (Window window : Window.getWindows()) {
                    if (window instanceof JDialog dialog && dialog.isShowing()
                            && "longTaskDialog".equals(dialog.getName())) {
                        JProgressBar bar = ComponentUtilities.findComponent(dialog.getContentPane(), JProgressBar.class,
                                                                            _ -> true);
                        percentageShown.set(bar.isStringPainted());
                        moving.set(bar.isIndeterminate());
                    }
                }
            });
            watcher.start();
            progress.start(InferenceProgress.Stage.LEARNING);
            try {
                LongTask.run(null, "title", progress, () -> {
                    Thread.sleep(1000);
                    return null;
                });
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            } finally {
                watcher.stop();
            }
        });
        assertFalse(percentageShown.get(), "a percentage was shown");
        assertTrue(moving.get(), "the bar did not move");
    }

    /**
     * Runs the work as a long task from the window thread; meanwhile it notes whether the dialog appears and, if
     * asked, presses its «Stop».
     *
     * @return what the work computes, or the exception the long task ends with
     */
    private static Object onTheWindowThread(AtomicBoolean dialogSeen, boolean pressStop, InferenceProgress progress,
                                            LongTask.Work<Object, Exception> work) throws Exception {
        Object[] outcome = new Object[1];
        SwingUtilities.invokeAndWait(() -> {
            Timer watcher = new Timer(100, _ -> {
                for (Window window : Window.getWindows()) {
                    if (window instanceof JDialog dialog && dialog.isShowing()
                            && "longTaskDialog".equals(dialog.getName())) {
                        dialogSeen.set(true);
                        if (pressStop) {
                            stopButtonOf(dialog).doClick();
                        }
                    }
                }
            });
            watcher.start();
            try {
                outcome[0] = LongTask.run(null, "title", progress, work);
            } catch (Exception failure) {
                outcome[0] = failure;
            } finally {
                watcher.stop();
            }
        });
        return outcome[0];
    }

    private static JButton stopButtonOf(JDialog dialog) {
        return ComponentUtilities.findComponent(dialog.getContentPane(), JButton.class,
                                                button -> "stopLongTaskButton".equals(button.getName()));
    }
}
