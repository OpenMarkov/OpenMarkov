package org.openmarkov.gui.productTour.tour;

import java.awt.Component;
import java.awt.event.MouseEvent;

/**
 * Override inputs that tours use often.
 */
public class PredefinedOverrideInputs {
    
    
    /**
     * Returns an override input that lets the mouse enter, exit and move events reach the target.
     */
    public static OverrideInput allowHover(Component target) {
        return new OverrideInput(target, true)
                .allowProcessMouseEventWhen((keyEvent, component) ->
                                                    component == target && (
                                                            keyEvent.getID() == MouseEvent.MOUSE_ENTERED || keyEvent.getID() == MouseEvent.MOUSE_EXITED
                                                                    || keyEvent.getID() == MouseEvent.MOUSE_MOVED
                                                    )
                );
        
    }
    
}
