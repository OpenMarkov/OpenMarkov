package org.openmarkov.gui.productTour.tour.action;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.gui.productTour.tour.Tour;
import org.openmarkov.gui.productTour.tour.TourEffects;

/**
 * An action requester that leaves each requested action to the user.
 */
public final class UserActionRequester extends ActionRequester {
    
    public UserActionRequester(Tour tour) {
        super(tour);
    }
    
    @Override protected void text(@NotNull TextRequest textRequest) {
    
    }
    
    @Override protected void click(@NotNull ClickRequest clickRequest, @NotNull Runnable done) {
    
    }
    
    
    @Override protected void doMessage(TourEffects.ShowMessage message) {

    }
    
}
