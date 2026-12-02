package org.openmarkov.plugin;

/**
 * The groups of classes that a {@link PluginSearch} can search: those of OpenMarkov (whose names start with
 * {@code org.openmarkov}), those of the Java runtime, and those of the other libraries on the classpath.
 */
public enum PluginClassCategory {
    OPENMARKOV,
    JAVA,
    EXTERNAL_DEPENDENCY,
}
