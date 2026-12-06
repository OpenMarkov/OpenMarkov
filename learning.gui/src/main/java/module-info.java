/**
 * The dialogs to learn a network from a case database, including interactive learning, in which the user accepts
 * or rejects each proposed edit.
 */
open module org.openmarkov.learning.gui {
	requires org.openmarkov.core;
	requires org.openmarkov.gui;
	requires org.openmarkov.learning.core;
	requires org.openmarkov.learning.algorithm;
	requires org.openmarkov.learning.metric;
	requires org.apache.commons.io;
	requires swing.layout;
	requires java.logging;
    requires org.jetbrains.annotations;
    requires java.desktop;
    requires org.apache.poi.poi;
    requires org.openmarkov.io;
    
    exports org.openmarkov.learning.gui;
	exports org.openmarkov.learning.gui.localize;
	exports org.openmarkov.learning.gui.interactive;

    provides org.openmarkov.core.localize.spi.LocalizeResourcesProvider with org.openmarkov.learning.gui.localize.LearningGUIResourceBundleProvider;
    provides org.openmarkov.gui.toolplugin.ToolPlugin with org.openmarkov.learning.gui.LearningPlugin;
}
