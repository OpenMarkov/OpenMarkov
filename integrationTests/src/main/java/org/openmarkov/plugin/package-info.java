/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Finds the classes on the classpath that extend a type or carry an annotation. The program does not use it: the
 * tests use it to check that the list of each registry and the declarations of each service hold every class they
 * should, and the tools of static analysis to go through the classes of OpenMarkov.
 *
 * <p>A caller starts a {@link PluginSearch}, narrows it with filters and reads the classes as a list, a stream or
 * an {@link ExtensionTree}; the classes of each {@link PluginClassCategory} are listed and loaded once per run. The
 * diagram shows one search, the one that checks the list of network constraints.
 * <p><img src="doc-files/plugin-discovery.png" alt="Sequence diagram of a plugin search" style="max-width:100%">
 */
package org.openmarkov.plugin;
