/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.model.network.potential.Potential;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Gives the {@link Potential} types that a {@link PotentialPanel} subclass edits. The annotation does not make the panel
 * known: its class must also be added to the list {@link PotentialPanelManager#PANEL_CLASSES}, the only place where
 * the program looks.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface PotentialPanelPlugin {
    /**
     * The potential classes whose potentials the annotated panel edits.
     */
    Class<? extends Potential>[] potentialClasses();
}
