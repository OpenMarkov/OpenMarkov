package org.openmarkov.learning.metric.cmi.accuracy;


import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.learning.metric.cache.Cache;
import org.openmarkov.learning.metric.Metric;
import org.openmarkov.learning.metric.annotation.MetricType;
import org.openmarkov.learning.metric.cmi.util.MetricUtils;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.openmarkov.learning.metric.cmi.util.MetricUtils.*;

/**
 * Metric that scores a classifier network by its accuracy: the fraction of the cases of the database whose class it
 * predicts right. The cases are split into {@value #KFOLD} folds, and the counts used to predict a case come from the
 * training set of its fold. It scores naive Bayes networks or, after {@link #setAugmentedNet(boolean)},
 * naive Bayes networks with links between features.
 */
@MetricType(name = "Accuracy", classConditionedMetric = true)
public class Accuracy extends Metric {


    //Frequencies two-dimensional crosstab for an attribute and the class variable
    private Map<String, double[][][]> crossTabs = new HashMap<>();

    //Frequencies of each value for the class variable in the training set of each fold
    private double[][] trainingClassCounts;

    //Three dimensional crosstab: attribute, parent, class
    private Map<String, double[][][][]> _2ndLevelCrosstab = new HashMap<>();

    //Flag to use relations between attributes apart from the class (augmented NB)
    private boolean augmentedNet = false;

    private Dataset dataset;
    private double alpha = 0;
    public static final int KFOLD = 10;

    protected String classVariable;
    protected MetricUtils utils;


    private int[][] training;
    private int[][] test;


    /**
     * Returns the accuracy of the classifier that the network would be with the change that {@code nodePotential}
     * stands for; its values are not used. For a naive Bayes network, the features are the heads of the links of the
     * network plus the second variable of the table. For an augmented network, a link is added from the first
     * variable of the table to the second or, when one of them is the class, the second becomes a parent of every
     * other feature that has fewer than two parents.
     */
    @Override
    public double score(TablePotential nodePotential) {
        double score;
        if(!augmentedNet){
            score = scoreNB(nodePotential);
        }else{
            score = scoreAugmentedNet(new Variable[]{nodePotential.getVariable(0), nodePotential.getVariable(1)});
        }
        return score;
    }

    /**
     * For an augmented network, rebuilds the cache and returns the accuracy of the network with the link of
     * {@code edit}; otherwise returns the cached score of {@code edit}: the accuracy of the network after it.
     */
    @Override
    public double getScore(PNEdit edit) {
        if(augmentedNet){
            initCache();
            return score(new TablePotential(Arrays.asList(((BaseLinkEdit) edit).getVariableFrom(),
                                                          ((BaseLinkEdit) edit).getVariableTo()), PotentialRole.CONDITIONAL_PROBABILITY));
        }
        return super.getScore(edit);
    }


    /**
     * Return the accuracy of the augmented NB model made of the links between features of the network plus a link
     * from {@code v[0]} to {@code v[1]}. When one of them is the class, {@code v[1]} becomes instead a parent of every
     * other feature that has fewer than two parents.
     * @param v origin and destination of the link to score. Each pair of the model is {child, parent}
     */
    private double scoreAugmentedNet(Variable[] v){
        LinkedList<Variable[]> augmentedNet = getLinksBetweenFeatures();

        if(!v[0].getName().equals(getRootNode().getName()) && !v[1].getName().equals(getRootNode().getName())){
            augmentedNet.add(new Variable[]{v[1], v[0]});
        }else{
            // v[1] is the candidate superparent: every feature without a second parent becomes its child
            getNonRootNodes().stream().filter(n->n.getNumParents()<2 && !n.getName().equals(v[1].getName())).forEach(child ->{
                augmentedNet.add(new Variable[]{child.getVariable(), v[1]});
            });
        }

        return computeAugmentedNetAccuracy(augmentedNet);
    }


    /** The links between features that the network already has, each as the pair {child, parent}. */
    private LinkedList<Variable[]> getLinksBetweenFeatures(){
        LinkedList<Variable[]> links = new LinkedList<>();
        getNonRootNodes().stream().filter(n -> n.getNumParents() > 1).toList().forEach(node -> {
            links.add(new Variable[]{node.getVariable(),
                    node.getParents().stream().filter(n -> n != getRootNode()).toList().get(0).getVariable()});
        });
        return links;
    }


    private double scoreNB(TablePotential nodePotential){
        Set<Variable> variables = new HashSet<>();
        variables.add(nodePotential.getVariable(1));
        if(!probNet.getLinks().isEmpty()){
            variables.addAll(super.probNet.getLinks().stream().map(Link::getTo).map(Node::getVariable).toList());
        }
        return computeNBNetAccuracy(variables);
    }

    private double scoreNB(Variable variable, boolean addLink){
        Set<Variable> variables = !probNet.getLinks().isEmpty()?
                super.probNet.getLinks()
                             .stream()
                             .map(Link::getTo)
                             .map(Node::getVariable)
                             .collect(Collectors.toSet()) : new HashSet<>();
        if(addLink){
            variables.add(variable);
        }else{
            variables.remove(variable);
        }
        return computeNBNetAccuracy(variables);
    }


    /**
     * Computes the accuracy of the naive Bayes classifier whose features are {@code variables}.
     * @param variables list of variables that conforms the model
     * @return accuracy value
     */
    public double computeNBNetAccuracy(Collection<Variable> variables){
        int counter = 0;

        for(int i=0; i<dataset.getTest().length; i++){
            checkNotStopped();
            for (int[] row : dataset.getTest()[i]) {
                if(row[getClassVariableIndex()]==predictClassValue(row, variables, i)){
                    counter++;
                }
            }
        }

        return (double) counter/caseDatabase.getNumCases();
    }


    /**
     * Computes the accuracy of an augmented NB net
     * @param variables the links between features, each as the pair {child, parent}
     */
    public double computeAugmentedNetAccuracy(List<Variable[]> variables){

        int counter = 0;

        for(int it =0; it<dataset.getTest().length; it++){
            for (int[] row : dataset.getTest()[it]) {
                int predictedClass = predictClassValueAugmentedNB(row, variables, it);
                if(row[getClassVariableIndex()]==predictedClass){
                    counter++;
                }
            }
        }
        return (double) counter/caseDatabase.getNumCases();
    }


    /**
     * Returns the index of the most probable class state for a case under the naive Bayes classifier with the
     * features {@code variables}; ties go to the lowest index
     * @param row case used to predict the class
     * @param variables list of variables that conform the model
     * @param it fold of the case: only its training set is used
     * @return the most probable class
     */
    public int predictClassValue(int[] row, Collection<Variable> variables, int it){
        double[] classCounts = getTrainingClassCounts(it);
        int trainingSize = dataset.getTraining()[it].length;
        // Logarithms, so that many features do not make the product vanish
        double[] logProbs = new double[classCounts.length];
        for(int j=0; j<classCounts.length; j++){
            logProbs[j] = Math.log(classCounts[j]/trainingSize);
        }

        for (Variable variable : variables) {
            int index = getIndexVariable(variable.getName());
            double[][] crossTab = crossTabs.get(variable.getName())[it];
            for(int j=0; j<classCounts.length; j++){
                // A class absent from the training set is already impossible
                if(classCounts[j] > 0){
                    // Alpha is added once per state, so that the probabilities of the states add up to one
                    logProbs[j] += Math.log((crossTab[row[index]][j] + alpha)/(classCounts[j] + alpha*variable.getNumStates()));
                }
            }
        }

        int predictedClass = 0;
        for(int j=1; j<logProbs.length; j++){
            if(logProbs[j] > logProbs[predictedClass]){
                predictedClass = j;
            }
        }
        return predictedClass;
    }

    /** Number of cases of each class in the training set of a fold. */
    private double[] getTrainingClassCounts(int it){
        if(trainingClassCounts == null){
            int numClasses = getRootNode().getVariable().getNumStates();
            int classIndex = getClassVariableIndex();
            trainingClassCounts = new double[KFOLD][numClasses];
            for(int fold=0; fold<KFOLD; fold++){
                for (int[] trainingRow : dataset.getTraining()[fold]) {
                    trainingClassCounts[fold][trainingRow[classIndex]]++;
                }
            }
        }
        return trainingClassCounts[it];
    }

    /**
     * Returns the index of the most probable class state for a case under an augmented NB model; ties go to the
     * lowest index
     * @param row the case
     * @param van pairs {child, parent} of the links between features
     * @param it fold of the case: only its training set is used
     */
    public int predictClassValueAugmentedNB(int[] row, List<Variable[]> van, int it){
        double[] classCounts = getTrainingClassCounts(it);
        int trainingSize = dataset.getTraining()[it].length;
        double[] logProbs = new double[classCounts.length];
        for(int j=0; j<classCounts.length; j++){
            logProbs[j] = Math.log(classCounts[j]/trainingSize);
        }

        // The child of a link takes part only through the factor of the link, as in the learned network
        Set<String> children = van.stream().map(arc -> arc[0].getName()).collect(Collectors.toSet());

        for (Variable variable : getNonRootNodes().stream().map(Node::getVariable).toList()) {
            if(children.contains(variable.getName())){
                continue;
            }
            int index = getIndexVariable(variable);
            double[][] crossTab = crossTabs.get(variable.getName())[it];
            for(int j=0; j<classCounts.length; j++){
                if(classCounts[j] > 0){
                    logProbs[j] += Math.log((crossTab[row[index]][j] + alpha)/(classCounts[j] + alpha*variable.getNumStates()));
                }
            }
        }

        // Each link weighs every class with the counts of that class, not only the class of the case
        for (Variable[] arc : van) {
            for(int j=0; j<classCounts.length; j++){
                if(classCounts[j] > 0){
                    logProbs[j] += Math.log(getProb(arc[0], arc[1], row, it, j));
                }
            }
        }

        // A class whose probability is undefined (no training case with its parent value, and alpha 0) never wins
        int predictedClass = 0;
        double best = Double.NEGATIVE_INFINITY;
        for(int j=0; j<logProbs.length; j++){
            if(logProbs[j] > best){
                best = logProbs[j];
                predictedClass = j;
            }
        }
        return predictedClass;
    }


    /** Returns the probability of the value of the child in the case, given the value of its parent and the class. */
    protected double getProb(Variable child, Variable parent, int[] row, int it, int classValue){
        double[][][][] ct = _2ndLevelCrosstab.get(child.getName()+"-"+parent.getName());
        double count = 0;

        double value = ct[it][row[getIndexVariable(child)]][row[getIndexVariable(parent)]][classValue];
        for(int i=0; i < child.getNumStates(); i++){
            count+=ct[it][i][row[getIndexVariable(parent)]][classValue];
        }
        
        return (value + alpha) / (count + alpha * child.getNumStates());
    }



    /** Returns, for each fold, the number of cases of its training set with each pair (state of n, class state). */
    private double[][][] buildProbDistributionForNode(Node n){
        double[][][] crossTab = new double[10][n.getVariable().getNumStates()][getRootNode().getVariable().getNumStates()];

        IntStream.range(0,10).forEach(it->{
            TablePotential potential = getAbsoluteFrequencies(probNet, caseDatabase, getRootNode(),
                                                            new ArrayList<>(Arrays.asList(getRootNode().getVariable(), n.getVariable())), dataset.getTraining()[it]);
            int rootStates = getRootNode().getVariable().getNumStates();

            for(int i=0; i<n.getVariable().getNumStates();i++){
                crossTab[it][i]=Arrays.copyOfRange(potential.getValues(), i*rootStates, (i+1)*rootStates);
            }
        });

        return crossTab;
    }



    /**
     * Builds the folds (the first time) and the count tables, and takes the accuracy of the network as it is as its
     * score. For a naive Bayes network, also caches the accuracy after adding and after removing the link from the
     * class to each feature.
     */
    @Override
    protected void initCache() {
        this.cache = new Cache();
        dataset = dataset==null? new Dataset(caseDatabase, KFOLD):dataset;
        utils = new MetricUtils(probNet, classVariable);
        cachedNodeScores = new HashMap<>();
        cache.flush(probNet);
        cachedScore = 0;
        this.training=dataset.getTraining()[0];
        this.test=dataset.getTest()[0];

        if(augmentedNet){
            getNonRootNodes().forEach(n1->{
                crossTabs.put(n1.getName(), buildProbDistributionForNode(n1));
                getNonRootNodes().forEach(n2->{
                    build2ndLevelProbDistribution(n1, n2);
                });
            });
            // The score of the network is the accuracy of the classifier that it has now
            cachedScore = computeAugmentedNetAccuracy(getLinksBetweenFeatures());

        }else{
            getNonRootNodes().forEach(n ->{
                crossTabs.put(n.getName(), buildProbDistributionForNode(n));
            });
            getNonRootNodes().forEach(node ->{
                AddLinkEdit addEdit = new AddLinkEdit(probNet, getRootNode().getVariable(), node.getVariable(), true);
                cache.cacheScore(addEdit, this.score(addEdit, false));
                RemoveLinkEdit remEdit = new RemoveLinkEdit(probNet, getRootNode().getVariable(), node.getVariable(), true);
                cache.cacheScore(remEdit,  this.score(remEdit, false));
            });
            cachedScore = computeNBNetAccuracy(probNet.getLinks().stream().map(Link::getTo).map(Node::getVariable)
                                                      .collect(Collectors.toSet()));
        }
    }



    /**
     * Counts, in the training set of each fold, the cases with each combination of states of {@code n1}, {@code n2}
     * and the class; stores the result under the key {@code "n1-n2"} (the node names) and returns it.
     */
    protected double[][][][] build2ndLevelProbDistribution(Node n1, Node n2){
        int rootStates = getRootNode().getVariable().getNumStates();
        int fstStates = n1.getVariable().getNumStates();
        int sndStates = n2.getVariable().getNumStates();
        double[][][][] crossTab = new double[KFOLD][fstStates][sndStates][rootStates];

        for(int it=0; it<KFOLD; it++){
            checkNotStopped();
            // The table has the variables in the order (n1, class, n2), and the first one changes fastest
            double[] values = buildAbsoluteFreqCrossTab(probNet, caseDatabase, n1, n2, getRootNode(),  dataset.getTraining()[it]).getValues();
            for(int i=0; i<fstStates;i++){
                for(int j=0; j<sndStates; j++){
                    for(int k=0; k<rootStates; k++){
                        crossTab[it][i][j][k] = values[i + fstStates * (k + rootStates * j)];
                    }
                }
            }
        }
        _2ndLevelCrosstab.put(n1.getName()+"-"+n2.getName(), crossTab);
        return crossTab;
    }


    /** Discards the cache, so that it is built again the next time a score is needed. */
    public void resetCache(){
        this.cache=null;
    }




    /**
     * Returns {@link #score(TablePotential)} for the frequencies of the class and the head of {@code edition} in the
     * training set of the first fold. {@code change} is ignored.
     */
    protected double scoreEdit(BaseLinkEdit edition, boolean change) {
        return score(getAbsoluteFrequencies(edition.getProbNet(), caseDatabase, getRootNode(), new ArrayList<>(Arrays.asList(getRootNode().getVariable(), edition.getVariableTo())), dataset.getTraining()[0]));
    }

    @Override protected double score(AddLinkEdit edition, boolean change) {
        return augmentedNet ? scoreAugmentedNet(new Variable[]{edition.getVariableFrom(), edition.getVariableTo()}) :
                scoreNB(edition.getVariableTo(), true);
    }

    @Override protected double score(RemoveLinkEdit edition, boolean change) {
        return augmentedNet ? scoreAugmentedNet(new Variable[]{edition.getVariableFrom(), edition.getVariableTo()}) :
                scoreNB(edition.getVariableTo(), false);
    }

    protected List<Node> getNonRootNodes(){
        return utils.getNonRootNodes();
    }

    private int getIndexVariable(String name){
        return caseDatabase.getVariables().indexOf(caseDatabase.getVariable(name));
    }

    private int getIndexVariable(Variable variable){
        return caseDatabase.getVariables().indexOf(variable);
    }

    private int getClassVariableIndex(){
        return caseDatabase.getVariables().indexOf(caseDatabase.getVariable(classVariable));
    }

    protected Node getRootNode(){
        return utils.getRootNode();
    }

    public void setClassVariable(String classVariable) {
        this.classVariable = classVariable;
    }

    public void setAugmentedNet(boolean augmentedNet) {
        this.augmentedNet = augmentedNet;
    }

    public void setAlpha(double alpha) {
        this.alpha = alpha;
    }

    public double getAlpha() {
        return alpha;
    }

/*    @Override
    public void undoableEditHappened(UndoableEditEvent event) {
        if(!augmentedNet){
            super.undoableEditHappened(event);
        }
    }

    @Override
    public void undoEditHappened(UndoableEditEvent event) {
        if(!augmentedNet){
            super.undoEditHappened(event);
        }

    }*/

}
