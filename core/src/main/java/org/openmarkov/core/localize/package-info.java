/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Localization of the user-facing texts: the bundles that hold them and the objects that are shown through them.
 *
 * <p>{@link StringDatabase} is the store of the texts: it reads the bundles of every
 * {@link org.openmarkov.core.localize.spi.LocalizeResourcesProvider}, in the language in force, and returns the
 * text of a key. A {@link Localizable} object names the key of its text; a {@link ClassLocalizable} uses the name
 * of its class as that key. The bundles are XML files, read by {@link XMLResourceBundle}.
 */
package org.openmarkov.core.localize;
