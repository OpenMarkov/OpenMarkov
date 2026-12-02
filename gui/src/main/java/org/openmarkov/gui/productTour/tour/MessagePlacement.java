package org.openmarkov.gui.productTour.tour;

/**
 * Where a tour message is placed with respect to a component: outside it, next to one of its sides; inside it, against
 * one of its sides; or at its center.
 */
public enum MessagePlacement {
    CENTER_OF_COMPONENT,
    TOP,
    BOTTOM,
    RIGHT,
    LEFT,
    TOP_INSIDE,
    BOTTOM_INSIDE,
    RIGHT_INSIDE,
    LEFT_INSIDE;
    
    /**
     * The vertical alignment of a message with respect to the component.
     */
    public enum VerticalPlacement{
        TOP,
        CENTER,
        BOTTOM,
    }
    
    /**
     * The horizontal alignment of a message with respect to the component.
     */
    public enum HorizontalPlacement{
        LEFT,
        CENTER,
        RIGHT,
    }
    
    VerticalPlacement verticalPlacement(){
        return switch (this){
            case TOP, TOP_INSIDE -> VerticalPlacement.TOP;
            case BOTTOM, BOTTOM_INSIDE -> VerticalPlacement.BOTTOM;
            case RIGHT, RIGHT_INSIDE, CENTER_OF_COMPONENT, LEFT, LEFT_INSIDE -> VerticalPlacement.CENTER;
        };
    }
    
    HorizontalPlacement horizontalPlacement(){
        return switch (this){
            case TOP, TOP_INSIDE, CENTER_OF_COMPONENT, BOTTOM, BOTTOM_INSIDE -> HorizontalPlacement.CENTER;
            case RIGHT, RIGHT_INSIDE -> HorizontalPlacement.RIGHT;
            case LEFT, LEFT_INSIDE -> HorizontalPlacement.LEFT;
        };
    }
    
    boolean isInside(){
        return switch (this){
            case CENTER_OF_COMPONENT, LEFT_INSIDE, RIGHT_INSIDE, BOTTOM_INSIDE, TOP_INSIDE -> true;
            case TOP, LEFT, RIGHT, BOTTOM -> false;
        };
    }
    
}
