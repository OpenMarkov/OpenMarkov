package org.openmarkov.gui.productTour.tour;

import org.jetbrains.annotations.Nullable;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The effects that a {@link Tour} applies to the windows it covers while it asks the user for an action.
 */
public final class TourEffects {
    
    /**
     * An effect that cancels another effect while both are applied.
     */
    public record Deny(TourEffect tourEffect) implements TourEffect {
    }
    
    /**
     * An effect that shades the covered windows with the color, except the areas that the
     * {@link SkipBackgroundOnComponent} effects leave clear. When several are applied, the last one is used.
     */
    public record UseBackground(Color color) implements TourEffect {
    }
    
    /**
     * An effect that draws, with the color and the stroke, the outline of a shape on the component; {@code at} gives
     * the shape in the coordinates of the component. The constructors that omit them use a rounded rectangle that
     * surrounds the component with a margin of five pixels, and a stroke three pixels wide.
     */
    public record DrawBorderOn(Color color, Component component,
                               Function<Component, ? extends Shape> at, @Nullable Stroke stroke) implements TourEffect {
        
        private static final Stroke DEFAULT_STROKE = new BasicStroke(3);
        
        public DrawBorderOn(Color color, Component component, Function<Component, ? extends Shape> at) {
            this(color, component, at, DrawBorderOn.DEFAULT_STROKE);
        }
        
        public DrawBorderOn(Color color, Component component, Supplier<? extends Shape> at) {
            this(color, component, ignored -> at.get(), DrawBorderOn.DEFAULT_STROKE);
        }
        
        public DrawBorderOn(Color color, Component component) {
            this(color, component, paintComponent ->
                         new RoundRectangle2D.Double(-5, -5, paintComponent.getWidth() + 10, paintComponent.getHeight() + 10, 10, 10),
                 DrawBorderOn.DEFAULT_STROKE);
        }
        
        public DrawBorderOn(Color color, Component component, Supplier<? extends Shape> at, Stroke stroke) {
            this(color, component, ignored -> at.get(), stroke);
        }
        
        public DrawBorderOn(Color color, Component component, Stroke stroke) {
            this(color, component, paintComponent ->
                         new RoundRectangle2D.Double(-5, -5, paintComponent.getWidth() + 10, paintComponent.getHeight() + 10, 10, 10),
                 stroke);
        }
        
    }
    
    /**
     * An effect that keeps a shape on the component clear of the background shading; {@code at} gives the shape in the
     * coordinates of the component. The constructor that omits it uses a rounded rectangle that surrounds the
     * component with a margin of five pixels.
     */
    public record SkipBackgroundOnComponent(Component component,
                                            Function<Component, ? extends Shape> at) implements TourEffect {
        
        public SkipBackgroundOnComponent(Component component, Supplier<? extends Shape> at) {
            this(component, ignored -> at.get());
        }
        
        public SkipBackgroundOnComponent(Component component) {
            this(component, paintComponent ->
                    new RoundRectangle2D.Double(-5, -5, paintComponent.getWidth() + 10, paintComponent.getHeight() + 10, 10, 10));
        }
        
    }
    
    /**
     * An effect that shows a text box with the message, placed as {@code placement} says with respect to the shape
     * that {@code componentBounds} gives for the component. With {@code hasContinueButton} the box has a Continue
     * button that runs the action in {@code onClicksContinueButton}. The glass pane stores in {@code drawnRect} and
     * {@code continueButtonRect} where it drew the box and the button. The constructors that omit them use
     * {@link MessagePlacement#BOTTOM}, the whole component and no Continue button.
     */
    public record ShowMessage(Component component, String message, MessagePlacement placement,
                              Function<Component, ? extends Shape> componentBounds,
                              AtomicReference<Rectangle> drawnRect,
                              boolean hasContinueButton, AtomicReference<Rectangle> continueButtonRect,
                              AtomicReference<Runnable> onClicksContinueButton) implements TourEffect {
        
        public ShowMessage(Component component, String message, MessagePlacement placement, Function<Component, ? extends Shape> componentBounds) {
            this(component, message, placement, componentBounds,
                 new AtomicReference<>(null), false,
                 new AtomicReference<>(null), new AtomicReference<>(null));
        }
        
        public ShowMessage(Component component, String message, MessagePlacement placement, Supplier<? extends Shape> componentBounds) {
            this(component, message, placement, (ignored) -> componentBounds.get());
        }
        
        public ShowMessage(Component component, String message, MessagePlacement placement) {
            this(component, message, placement, TourEffects::whole);
        }
        
        public ShowMessage(Component component, String message, Function<Component, ? extends Shape> componentBounds) {
            this(component, message, MessagePlacement.BOTTOM, componentBounds);
        }
        
        public ShowMessage(Component component, String message, Supplier<? extends Shape> componentBounds) {
            this(component, message, MessagePlacement.BOTTOM, (ignored) -> componentBounds.get());
        }
        
        public ShowMessage(Component component, String message) {
            this(component, message, MessagePlacement.BOTTOM, TourEffects::whole);
        }
        
    }
    
    /** Returns the area of the whole component, in the coordinates of the component. */
    public static Rectangle whole(Component component) {
        return new Rectangle(component.getSize());
    }
    
    /**
     * An effect that a tour can apply to the windows it covers.
     */
    public static interface TourEffect {
    
    }
}
