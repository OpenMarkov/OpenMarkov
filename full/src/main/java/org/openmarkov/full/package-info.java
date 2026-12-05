/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The entry point of the OpenMarkov desktop application, and some plugins of the Tools menu.
 *
 * <p>{@link OpenMarkov} holds {@code main}: it opens the main window, or passes the files to open to an instance that
 * is already running. The plugins add entries to the Tools menu: {@link SaveProbnetImagePlugin} saves the network as
 * a PNG image and {@link SortProbnetPlugin} rearranges its nodes; {@link EditsHistoryPlugin},
 * {@link HoverLoggerPlugin} and {@link BreakPointPlugin} are tools for developers, shown only when the preferences
 * ask for them.
 */
package org.openmarkov.full;
