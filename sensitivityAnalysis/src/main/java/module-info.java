import org.openmarkov.sensitivityanalysis.localize.SensitivityAnalysisResourceBundleProvider;

/**
 * Sensitivity analysis: its model (which parameters vary, over what range, the kind of analysis and its results), the
 * dialogs that set it up and show its results, and the tool that opens them from the main window.
 */
open module org.openmarkov.sensitivityanalysis {
	requires org.openmarkov.core;
	requires org.openmarkov.gui;
	requires org.jfree.jfreechart;
    requires org.apache.logging.log4j;
    requires org.jetbrains.annotations;
    requires java.desktop;
	requires org.openmarkov.inference;
    requires swingx;
    
    exports org.openmarkov.sensitivityanalysis.localize;
	exports org.openmarkov.sensitivityanalysis.model;
	exports org.openmarkov.sensitivityanalysis.exceptions;
	exports org.openmarkov.sensitivityanalysis.dialog;
	
	provides org.openmarkov.core.localize.spi.LocalizeResourcesProvider with SensitivityAnalysisResourceBundleProvider;
	provides org.openmarkov.gui.toolplugin.ToolPlugin with org.openmarkov.sensitivityanalysis.SensitivityAnalysisPlugin;
}
