import org.openmarkov.sensitivityanalysis.localize.SensitivityAnalysisResourceBundleProvider;

/**
 * The model of sensitivity analysis: which parameters vary, over what range, and the kind of analysis and its
 * results.
 */
open module org.openmarkov.sensitivityanalysis {
	requires org.openmarkov.core;
	requires org.jfree.jfreechart;
    requires org.apache.logging.log4j;
    requires org.jetbrains.annotations;
    requires java.desktop;
	requires org.openmarkov.inference;
    requires swingx;
    
    exports org.openmarkov.sensitivityanalysis.localize;
	exports org.openmarkov.sensitivityanalysis.model;
	exports org.openmarkov.sensitivityanalysis.exceptions;
	
	provides org.openmarkov.core.localize.spi.LocalizeResourcesProvider with SensitivityAnalysisResourceBundleProvider;
}
