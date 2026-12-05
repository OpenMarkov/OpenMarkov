/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Framework of the product tours, the guided tours of the user interface.
 *
 * <p>A {@link Tour} covers each window it reaches with a {@link TourGlassPane}, which paints the messages and other
 * {@link TourEffects} and blocks the input except for the events that an {@link OverrideInput} lets through. Tours
 * are grouped by {@link ToursProvider}s, which {@link TourManager} finds at run time; the tours themselves are
 * written in other modules.
 */
package org.openmarkov.gui.productTour.tour;
