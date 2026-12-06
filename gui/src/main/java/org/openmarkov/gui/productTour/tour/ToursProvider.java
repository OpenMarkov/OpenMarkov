package org.openmarkov.gui.productTour.tour;

import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;

import java.util.List;

/**
 * A group of product tours, listed in the product tours menu; an implementation needs a public constructor without
 * parameters.
 * <p>
 * A new group is declared in two places of its module: in {@code module-info.java}, with
 * {@code provides org.openmarkov.gui.productTour.tour.ToursProvider with ...}, read when the program runs as modules
 * (tests, the IDE); and in the file of that name under {@code src/main/resources/META-INF/services}, one class per
 * line, read when it runs from the single jar {@code OpenMarkov.jar}. The program does not search for groups, it knows
 * only those declared. A test fails if one of the two places is missing.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
public interface ToursProvider {
    
    /**
     * Returns the name of the submenu that lists the tours of this group.
     */
    String name();
    List<Tour> tours();
    
}
