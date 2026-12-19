/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import java.awt.event.ActionEvent;

/**
 * Carries out the commands of the main window, each on the situation it is given.
 *
 * @author Manuel Arias
 */
@FunctionalInterface public interface CommandListener {
    
    /** Carries out the command that {@code event} names on {@code situation}. */
    void run(ActionEvent event, WindowSituation situation);
}
