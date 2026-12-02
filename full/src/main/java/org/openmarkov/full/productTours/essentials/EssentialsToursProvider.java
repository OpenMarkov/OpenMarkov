package org.openmarkov.full.productTours.essentials;

import org.openmarkov.gui.productTour.tour.Tour;
import org.openmarkov.gui.productTour.tour.ToursProvider;

import java.util.List;

/** The "Essentials" group of product tours, which holds {@link FirstTour}. */
public class EssentialsToursProvider implements ToursProvider {
    @Override public String name() {
        return "Essentials";
    }
    
    @Override public List<Tour> tours() {
        return List.of(new FirstTour());
    }
}
