/**
 * Evaluation of Bayesian networks: measures of how well a network, or a learning algorithm, predicts a case
 * database, with cross-validation and export of the results.
 */
open module org.openmarkov.bnEvaluation {
    requires org.openmarkov.core;
    requires org.openmarkov.gui;
    requires org.openmarkov.learning.core;
    requires org.openmarkov.learning.gui;
    requires org.openmarkov.learning.algorithm;
    requires org.openmarkov.learning.metric;
    requires org.jetbrains.annotations;
    requires java.desktop;
    requires org.openmarkov.inference;
    requires org.apache.commons.io;
    requires org.apache.poi.poi;
    requires org.apache.poi.ooxml;
    requires swing.layout;
    requires org.apache.logging.log4j;
    requires org.openmarkov.io;
    requires swingx;

    exports org.openmarkov.bnEvaluation;
    exports org.openmarkov.bnEvaluation.measures;
    exports org.openmarkov.bnEvaluation.exceptions;
    exports org.openmarkov.bnEvaluation.export;

    provides org.openmarkov.core.localize.spi.LocalizeResourcesProvider with org.openmarkov.bnEvaluation.localize.BnEvaluationResourceBundleProvider;
    provides org.openmarkov.gui.toolplugin.ToolPlugin with
            org.openmarkov.bnEvaluation.plugins.BNEvaluationPlugin,
            org.openmarkov.bnEvaluation.plugins.CrossValidationPlugin,
            org.openmarkov.bnEvaluation.plugins.DataPreprocessingPlugin,
            org.openmarkov.bnEvaluation.plugins.SplitDatasetPlugin;
}
