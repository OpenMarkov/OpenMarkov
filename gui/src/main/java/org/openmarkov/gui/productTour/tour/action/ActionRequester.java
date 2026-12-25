package org.openmarkov.gui.productTour.tour.action;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.gui.productTour.tour.MessagePlacement;
import org.openmarkov.gui.productTour.tour.OverrideInput;
import org.openmarkov.gui.productTour.tour.PredefinedOverrideInputs;
import org.openmarkov.gui.productTour.tour.Tour;
import org.openmarkov.gui.productTour.tour.TourEffects;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JMenuItem;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Asks the user, during a {@link Tour}, to click on a component, to type a text or to read a message, and waits until it
 * is done. Each request blocks the calling thread until then, so it must not be made from the event dispatch thread,
 * which has to deliver the user's input. Subclasses are told of each request through {@link #text}, {@link #click} and
 * {@link #doMessage}, called once the request is set up and before the wait.
 */
public abstract class ActionRequester {
    
    protected final Tour tour;
    
    protected ActionRequester(Tour tour) {
        this.tour = tour;
        
    }
    
    /** Runs {@code action}, which sets up the request, and waits until the semaphore that it receives is released. */
    private void request(List<TourEffects.TourEffect> tourEffects, Consumer<Semaphore> action) {
        var previousOverrideInputs = this.tour.getAllOverrideInputs();
        this.tour.applyEffects(tourEffects);
        Semaphore done = new Semaphore(0);
        action.accept(done);
        try {
            this.tour.repaintWindows();
            done.acquire();
        } catch (InterruptedException e) {
            throw new UnreachableException(e);
        }
        this.tour.removeEffects(tourEffects);
        var currentOverrideInputs = this.tour.getAllOverrideInputs();
        currentOverrideInputs.stream()
                             .filter(Predicate.not(previousOverrideInputs::contains))
                             .forEach(this.tour::removeOverrideInput);
        
    }
    
    /**
     * Asks the user to type in the component of the request, and returns when, after a key event, its text meets the
     * request's condition. Meanwhile the component has a green border and is kept clear of the background shading, the
     * request's message is shown and the {@code configUI} effects are applied; at the end they are removed, together
     * with the override inputs added for the request.
     */
    public final void requestText(@NotNull TextRequest textRequest, TourEffects.TourEffect... configUI) {
        var effects = new ArrayList<TourEffects.TourEffect>(configUI.length + 2);
        if (textRequest.getMessage() != null) {
            effects.add(textRequest.getMessage());
        }
        effects.add(new TourEffects.SkipBackgroundOnComponent(textRequest.getComponent()));
        effects.add(new TourEffects.DrawBorderOn(Color.GREEN, textRequest.getComponent()));
        Collections.addAll(effects, configUI);
        this.request(effects, done -> {
                         ComponentUtilities.parentsWithSelfUpToWindow(textRequest.getComponent())
                                           .forEach(component -> {
                                               this.tour.addOverrideInput(PredefinedOverrideInputs.allowHover(component));
                                           });
                         this.tour.addOverrideInput(new OverrideInput(textRequest.getComponent(), false)
                                                            .allowProcessMouseEventOn(MouseEvent.MOUSE_CLICKED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_PRESSED));
                         this.tour.addOverrideInput(new OverrideInput(textRequest.getComponent(), false)
                                                            .allowProcessKeyEventWhen((keyEvent, component) -> true)
                                                            .afterProcessingKeyEvent(((keyEvent, component) -> {
                                                                if (textRequest.getValidWhen().test(textRequest.getComponent())) {
                                                                    done.release();
                                                                }
                                                            })));
                         this.text(textRequest);
                     }
        );
    }
    
    /**
     * Called once a text request is set up, just before waiting for the user.
     */
    protected abstract void text(@NotNull TextRequest textRequest);
    
    /**
     * Asks the user for the click of the request, and returns when it is done. Only clicks of the requested kind inside
     * the request's area reach the component. Meanwhile the component, unless it is a menu item, has a green border and
     * is kept clear of the background shading, the request's message is shown and the {@code configUI} effects are
     * applied; at the end they are removed, together with the override inputs added for the request.
     */
    public final void requestClick(@NotNull ClickRequest clickRequest, TourEffects.TourEffect... configUI) {
        AtomicBoolean isSelected = new AtomicBoolean(false);
        var effects = new ArrayList<TourEffects.TourEffect>(configUI.length + 3);
        if (clickRequest.getMessage() != null) {
            effects.add(clickRequest.getMessage());
        }
        if (!(clickRequest.getComponent() instanceof JMenuItem)) {
            if (clickRequest.atWasManuallySet()) {
                effects.add(new TourEffects.SkipBackgroundOnComponent(clickRequest.getComponent(), clickRequest.getAt()));
                effects.add(new TourEffects.DrawBorderOn(Color.GREEN, clickRequest.getComponent(), clickRequest.getAt()));
            } else {
                effects.add(new TourEffects.SkipBackgroundOnComponent(clickRequest.getComponent()));
                effects.add(new TourEffects.DrawBorderOn(Color.GREEN, clickRequest.getComponent()));
            }
        }
        Collections.addAll(effects, configUI);
        
        this.request(effects, done -> {
                         ComponentUtilities.parentsWithSelfUpToWindow(clickRequest.getComponent())
                                           .forEach(component -> {
                                               this.tour.addOverrideInput(PredefinedOverrideInputs.allowHover(component));
                                           });
                         OverrideInput.MouseEventProcessor inputProcessor = (mouseEvent, ignored) -> {
                             switch (mouseEvent.getID()) {
                                 case MouseEvent.MOUSE_PRESSED -> {
                                     isSelected.set(true);
                                     var isDoubleClickRequested = switch (clickRequest.getClickKind()) {
                                         case CLICK, RIGHT_CLICK -> false;
                                         case DOUBLE_CLICK, DOUBLE_RIGHT_CLICK -> true;
                                     };
                                     if (mouseEvent.getClickCount() == 2 && isDoubleClickRequested) {
                                         done.release();
                                     }
                                 }
                                 case MouseEvent.MOUSE_EXITED -> isSelected.set(false);
                                 case MouseEvent.MOUSE_CLICKED -> done.release();
                                 case MouseEvent.MOUSE_RELEASED -> {
                                     if (isSelected.get()) {
                                         done.release();
                                     }
                                 }
                             }
                         };
                         OverrideInput actionExecutor = new OverrideInput(clickRequest.getComponent(), false)
                                 .allowProcessMouseEventOn(MouseEvent.MOUSE_CLICKED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_EXITED)
                                 .allowProcessMouseEventWhen((mouseEvent, ignored) -> switch (clickRequest.getClickKind()) {
                                     case CLICK -> mouseEvent.getButton() == MouseEvent.BUTTON1 && mouseEvent.getClickCount() == 1;
                                     case DOUBLE_CLICK ->
                                             mouseEvent.getButton() == MouseEvent.BUTTON1 && mouseEvent.getClickCount() == 2;
                                     case RIGHT_CLICK ->
                                             mouseEvent.getButton() == MouseEvent.BUTTON3 && mouseEvent.getClickCount() == 1;
                                     case DOUBLE_RIGHT_CLICK ->
                                             mouseEvent.getButton() == MouseEvent.BUTTON3 && mouseEvent.getClickCount() == 2;
                                 })
                                 .allowProcessMouseEventWhen((mouseEvent, component) -> clickRequest.getAt()
                                                                                                    .apply(component)
                                                                                                    .contains(mouseEvent.getPoint()));
                         actionExecutor = switch (clickRequest.getReactionMode()) {
                             case BEFORE_LISTENERS -> actionExecutor.beforeProcessingMouseEvent(inputProcessor);
                             case AFTER_LISTENERS -> actionExecutor.afterProcessingMouseEvent(inputProcessor);
                         };
                         this.tour.addOverrideInput(actionExecutor);
                         this.click(clickRequest, done::release);
                     }
        );
    }
    
    /**
     * Called once a click request is set up, just before waiting for the user.
     *
     * @param done ends the wait, for who makes the click without sending the component the events of the mouse
     */
    protected abstract void click(@NotNull ClickRequest clickRequest, @NotNull Runnable done);
    
    /**
     * Shows the contents in a message with a Continue button, placed with respect to the component, or to the active
     * window when {@code component} is {@code null}, and returns when the user presses Continue. The {@code configUI}
     * effects are applied meanwhile.
     */
    public void requestPopInfo(Component component, String contents, MessagePlacement placement, TourEffects.TourEffect... configUI) {
        var message = new TourEffects.ShowMessage(component == null ? this.tour.getActiveWindow() : component, contents, placement, TourEffects::whole,
                                                  new AtomicReference<>(null), true,
                                                  new AtomicReference<>(null), new AtomicReference<>(null));
        this.tour.applyEffects(message);
        this.request(Arrays.asList(configUI), done -> {
            message.onClicksContinueButton().set(done::release);
            this.doMessage(message);
        });
        this.tour.removeEffects(message);
    }
    
    /**
     * Called once a message with a Continue button is shown, just before waiting for the user to press the button.
     */
    protected abstract void doMessage(TourEffects.ShowMessage message);
    
}
