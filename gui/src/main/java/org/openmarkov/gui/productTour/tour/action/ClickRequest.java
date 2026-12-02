package org.openmarkov.gui.productTour.tour.action;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.gui.productTour.tour.MessagePlacement;
import org.openmarkov.gui.productTour.tour.TourEffects;
import org.openmarkov.gui.graphic.VisualElement;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A click that a tour asks the user for: on which component and in which area of it, of which kind, with which
 * message, and whether the tour reacts to it before or after the component's own listeners. It is built with chained
 * calls; by default it is a single left click in the area given by the component's {@code getBounds()}, handled after
 * the listeners.
 */
public class ClickRequest {
    
    private final @NotNull Component component;
    private @NotNull ClickKind clickKind;
    private @NotNull ReactionMode reactionMode;
    
    private @NotNull Function<Component, Shape> at;
    private boolean atWasManuallySet;
    private @Nullable TourEffects.ShowMessage message;
    
    private ClickRequest(@NotNull Component component) {
        this.component = component;
        this.clickKind = ClickKind.CLICK;
        this.at = (ignored)-> component.getBounds();
        this.atWasManuallySet = false;
        this.reactionMode=ReactionMode.AFTER_LISTENERS;
    }
    
    public static ClickRequest of(@NotNull Component component){
        return new ClickRequest(component);
    }
    
    /**
     * Returns a request for a click on the shape of the element drawn in the network editor panel.
     */
    public static ClickRequest of(@NotNull NetworkEditorPanel networkEditorPanel, VisualElement node){
        return new ClickRequest(networkEditorPanel)
                .at(()->node.getShape((Graphics2D) networkEditorPanel.getGraphics()));
    }
    
    /**
     * Sets the area where the click must land, as a function of the component that receives the mouse event; the
     * area is compared with the mouse position in the coordinates of that component.
     */
    public ClickRequest at(@NotNull Function<Component, Shape> at) {
        this.at = at;
        this.atWasManuallySet=true;
        return this;
    }
    
    /**
     * Sets the area where the click must land; the area is compared with the mouse position in the coordinates of the
     * component.
     */
    public ClickRequest at(@NotNull Supplier<Shape> at) {
        this.at = (ignored)->at.get();
        this.atWasManuallySet=true;
        return this;
    }
    
    /**
     * Sets the message shown to the right of the area while the request lasts; it is placed with respect to the area
     * set before this call.
     */
    public @NotNull ClickRequest withMessage(@NotNull String message) {
        this.message=new TourEffects.ShowMessage(component, message, MessagePlacement.RIGHT, this.at);
        return this;
    }
    
    /**
     * Sets the message shown while the request lasts; it is placed with respect to the area set before this call.
     */
    public @NotNull ClickRequest withMessage(@NotNull String message, @NotNull MessagePlacement messagePlacement) {
        this.message=new TourEffects.ShowMessage(component, message, messagePlacement, this.at);
        return this;
    }
    
    public ClickRequest clickKind(ClickKind clickKind) {
        this.clickKind=clickKind;
        return this;
    }
    
    public ClickRequest reactionMode(ReactionMode reactionMode) {
        this.reactionMode=reactionMode;
        return this;
    }
    
    public @NotNull Component getComponent(){
        return this.component;
    }
    
    public @NotNull ClickKind getClickKind(){
        return this.clickKind;
    }
    
    public @NotNull Function<Component, Shape> getAt(){
        return this.at;
    }
    
    public @NotNull ReactionMode getReactionMode() {
        return this.reactionMode;
    }
    
    public @Nullable TourEffects.ShowMessage getMessage() {
        return this.message;
    }
    
    public boolean atWasManuallySet(){
        return atWasManuallySet;
    }
    
    /**
     * Whether the tour reacts to the click before or after the component's own listeners process it.
     */
    public enum ReactionMode {
        BEFORE_LISTENERS,
        AFTER_LISTENERS,
    }
    
    
}
