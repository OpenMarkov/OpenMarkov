package org.openmarkov.gui.productTour.tour;

import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;

import java.util.List;

/**
 * A group of product tours. The classes that implement it are found at run time and their tours are listed in the
 * product tours menu; an implementation needs a constructor without parameters.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
public interface ToursProvider {
    
    /**
     * Returns the name of the submenu that lists the tours of this group.
     */
    String name();
    List<Tour> tours();
    
}
