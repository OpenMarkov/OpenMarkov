/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * File choosers and routines to open and save networks and case databases from the windows of OpenMarkov.
 *
 * <p>{@link NetsIO} opens and saves networks, from a file or from a web address chosen in
 * {@link URLNetworkChooserDialog}. {@link NetworkOMFileChooser}, {@link DBReaderOMFileChooser} and
 * {@link DBWriterOMFileChooser} are the file choosers of networks and case databases, with one filter for each
 * format. {@link CaseDatabaseLoading} opens case databases.
 */
package org.openmarkov.gui.dialog.io;
