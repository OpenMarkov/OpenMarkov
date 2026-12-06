/**
 * The common part of learning networks from data: the learning manager, the base class of the learning
 * algorithms and the preprocessing of case databases.
 */
open module org.openmarkov.learning.core {
	requires org.openmarkov.core;
	requires commons.math3;
    requires org.jetbrains.annotations;
    requires org.apache.logging.log4j;
    
    exports org.openmarkov.learning.core;
	exports org.openmarkov.learning.core.algorithm;
	exports org.openmarkov.learning.core.util;
	exports org.openmarkov.learning.core.exception;
	exports org.openmarkov.learning.core.preprocess;

    uses org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
}
