/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.productTour.tour.action;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.productTour.tour.MessagePlacement;
import org.openmarkov.gui.productTour.tour.Tour;
import org.openmarkov.gui.productTour.tour.TourEffects;

import javax.swing.JFrame;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * An event of a step of a tour that comes when the next step is already shown, such as the click that follows the
 * release of the button, does not end that next step.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The tour needs a window")
class ALateEventOfAStepDoesNotEndTheNextOneTest {

    @Test void eachStepWaitsForItsOwnButton() throws Exception {
        List<String> ended = Collections.synchronizedList(new ArrayList<>());
        JFrame window = new JFrame();
        Tour tour = new Tour("two messages") {
            @Override protected void execute(ActionRequester requester) {
                for (String step : List.of("first", "second")) {
                    requester.requestPopInfo(null, step, MessagePlacement.CENTER_OF_COMPONENT);
                    ended.add(step);
                }
            }

            @Override protected void cleanUp() {
            }
        };
        ActionRequester user = new ActionRequester(tour) {
            private Runnable buttonOfTheFirst;

            @Override protected void text(@NotNull TextRequest textRequest) {
            }

            @Override protected void click(@NotNull ClickRequest clickRequest, @NotNull Runnable done) {
            }

            @Override protected void doMessage(@NotNull TourEffects.ShowMessage message) {
                Runnable button = message.onClicksContinueButton().get();
                if (buttonOfTheFirst == null) {
                    buttonOfTheFirst = button;
                    button.run();
                    return;
                }
                buttonOfTheFirst.run();
                CompletableFuture.delayedExecutor(300, TimeUnit.MILLISECONDS).execute(() -> {
                    ended.add("the button of the second");
                    button.run();
                });
            }
        };
        try {
            CompletableFuture.runAsync(() -> tour.launch(user, window)).get(20, TimeUnit.SECONDS);
        } finally {
            window.dispose();
        }

        assertEquals(List.of("first", "the button of the second", "second"), ended);
    }
}
