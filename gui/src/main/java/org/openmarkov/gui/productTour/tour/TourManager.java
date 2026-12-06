package org.openmarkov.gui.productTour.tour;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.stream.Collectors;

/**
 * Finds the product tours available in the application.
 */
public class TourManager {
    
    public static @Nullable Class<? extends Tour> CURRENT_TOUR_CLASS = null;
    
    /**
     * Returns, for each class that a module declares as a service implementing {@link ToursProvider}, a new instance
     * of it mapped to its tours.
     */
    public static @NotNull Map<? extends ToursProvider, List<Tour>> availableProductTours() {
        return ServiceLoader.load(ToursProvider.class).stream()
                            .map(ServiceLoader.Provider::get)
                            .collect(Collectors.toMap(toursProvider -> toursProvider, ToursProvider::tours));
    }
}
