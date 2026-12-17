/**
 * The algorithms that learn a network from a case database: PC, hill climbing, EM, naive Bayes and the
 * classifiers derived from it.
 */
open module org.openmarkov.learning.algorithm {
    requires transitive java.desktop;
    requires org.apache.logging.log4j;
    requires org.apache.poi.poi;

    requires transitive org.openmarkov.core;
    requires org.openmarkov.inference;
    requires transitive org.openmarkov.learning.core;
    requires org.openmarkov.learning.metric;
    requires org.jetbrains.annotations;
    
    
    exports org.openmarkov.learning.algorithm.em;
    exports org.openmarkov.learning.algorithm.hillclimbing;
    exports org.openmarkov.learning.algorithm.naivebayes;
    exports org.openmarkov.learning.algorithm.nbderived.common;
    exports org.openmarkov.learning.algorithm.nbderived.fanb;
    exports org.openmarkov.learning.algorithm.nbderived.kdb;
    exports org.openmarkov.learning.algorithm.nbderived.snb;
    exports org.openmarkov.learning.algorithm.nbderived.spnb;
    exports org.openmarkov.learning.algorithm.nbderived.treeaugmentednb;
    exports org.openmarkov.learning.algorithm.pc;
    exports org.openmarkov.learning.algorithm.pc.independencetester;
    exports org.openmarkov.learning.algorithm.scoreAndSearch;

    provides org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription with
            org.openmarkov.learning.algorithm.hillclimbing.HillClimbingDescription,
            //org.openmarkov.learning.algorithm.em.EMDescription,
            org.openmarkov.learning.algorithm.naivebayes.NaiveBayesDescription,
            org.openmarkov.learning.algorithm.nbderived.fanb.ForestAugmentedNBDescription,
            org.openmarkov.learning.algorithm.nbderived.kdb.KDBDescription,
            org.openmarkov.learning.algorithm.nbderived.snb.SelectiveNBDescription,
            org.openmarkov.learning.algorithm.nbderived.spnb.SuperParentNBDescription,
            org.openmarkov.learning.algorithm.nbderived.treeaugmentednb.TreeAugmentedNBDescription,
            org.openmarkov.learning.algorithm.pc.PCDescription;
}
