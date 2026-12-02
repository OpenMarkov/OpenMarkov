package org.openmarkov.bnEvaluation;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Manages the splitting of a {@link CaseDatabase} into training and test sets
 * using various strategies: random selection, first/last cases, cross-validation,
 * and multiple random samples.
 */
public class SplitSetManager {
    
    private CaseDatabase caseDatabase;
    private int numCases;
    private final Random random;

    /**
     * Creates a manager for the given case database, with a non-reproducible random source.
     *
     * @param caseDatabase the database to split
     */
    public SplitSetManager(CaseDatabase caseDatabase) {
        this(caseDatabase, new Random());
    }

    /**
     * Creates a manager whose splits are reproducible for a given seed.
     *
     * @param caseDatabase the database to split
     * @param seed         seed of the random source
     */
    public SplitSetManager(CaseDatabase caseDatabase, long seed) {
        this(caseDatabase, new Random(seed));
    }

    private SplitSetManager(CaseDatabase caseDatabase, Random random) {
        this.caseDatabase = caseDatabase;
        this.numCases = caseDatabase.getNumCases();
        this.random = random;
    }
    
    
    /**
     * Which cases {@link SplitSetManager#generateTestSet} takes for the test set: the first, the last
     * or random ones.
     */
    public enum GenerationOrder {
        TestsFirst,
        TestsLast,
        Random,
    }
    
    /**
     * Splits the database into {@code numTest} test cases, chosen as {@code generationOrder} says, and
     * the remaining training cases.
     */
    public SplitSet generateTestSet(int numTest, GenerationOrder generationOrder) {
        return switch (generationOrder) {
            case TestsFirst -> generateFirstTestSet(numTest);
            case TestsLast -> generateLastTestSet(numTest);
            case Random -> generateRandomTestSet(numTest);
        };
    }
    
    
    /**
     * Splits the database into {@code numTest} test cases chosen at random and the remaining training
     * cases; both keep the original order of the cases.
     *
     * @param numTest number of test cases
     * @return the resulting split containing test and training databases
     */
    public SplitSet generateRandomTestSet(int numTest) {
        //database information
        List<Variable> listaVariables = caseDatabase.getVariables();
        int numVariables = listaVariables.size();
        int[][] cases = caseDatabase.getCases();
        //declare test and train cases
        int numTrain = numCases - numTest;
        int[][] test_cases = new int[numTest][numVariables];
        int[][] train_cases = new int[numTrain][numVariables];
        // sample (of size numTest) of the numCases
        int[] sample = getSample(numTest, numCases);
        // test_index is a indicator: test_index[i]=1 if the i-th element is selected for test set
        int[] test_index = new int[numCases];
        for (int i = 0; i < numTest; i++) {
            test_index[sample[i]] = 1;
        }
        // split the set in test-set and train-set with test_index
        int itest = 0;
        int itrain = 0;
        for (int i = 0; i < numCases; i++) {
            if (test_index[i] == 1) {
                for (int j = 0; j < numVariables; j++) {
                    test_cases[itest][j] = cases[i][j];
                }
                itest = itest + 1;
            } else {
                for (int j = 0; j < numVariables; j++) {
                    train_cases[itrain][j] = cases[i][j];
                }
                itrain = itrain + 1;
            }
        }
        CaseDatabase testDatabase = new CaseDatabase(listaVariables, test_cases);
        CaseDatabase trainDatabase = new CaseDatabase(listaVariables, train_cases);
        SplitSet splitSet = new SplitSet(testDatabase, trainDatabase);
        return splitSet;
    }
    
    /**
     * Draws a random sample, without repetition, of {@code n} of the numbers 0, 1, ..., m - 1.
     *
     * @param n size of the sample
     * @param m size of the population
     *
     * @return {@code n} distinct numbers between 0 and m - 1, in the order they were drawn
     * @throws IllegalArgumentException if {@code n} is negative or greater than {@code m}
     */
    private int[] getSample(int n, int m) {
        if (n < 0 || n > m) {
            throw new IllegalArgumentException(
                    "Cannot draw a sample of size " + n + " from a population of size " + m + ".");
        }
        // array to save the sample
        int[] sample = new int[n];
        // the first m numbers are entered into the population
        List<Integer> population = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            population.add(i);
        }
        Random random = this.random;
        for (int i = 0; i < n; i++) {
            // random index from 0 to population.size()-1
            int index = random.nextInt(population.size());
            sample[i] = population.get(index);
            population.remove(index);
        }
        return sample;
    }
    
    /**
     * Randomly assigns {@code n} values of 1 and {@code m - n} values of 0.
     *
     * @param n number of ones
     * @param m size of the population (number of ones and zeros)
     *
     * @return an array of size {@code m} with 1 in the {@code n} chosen positions and 0 elsewhere
     * @throws IllegalArgumentException if {@code n} is negative or greater than {@code m}
     */
    private int[] getSplitSample(int n, int m) {
        if (n < 0 || n > m) {
            throw new IllegalArgumentException(
                    "Cannot draw a sample of size " + n + " from a population of size " + m + ".");
        }
        // array to save the sample. inicialize to 0
        int[] sample = new int[m];
        for (int i = 0; i < m; i++) {
            sample[i] = 0;
        }
        // the first m numbers are entered into the population
        List<Integer> population = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            population.add(i);
        }
        // random number generator
        Random random = this.random;
        for (int i = 0; i < n; i++) {
            // random index from 0 to population.size()-1
            int index = random.nextInt(population.size());
            sample[population.get(index)] = 1;
            population.remove(index);
        }
        return sample;
    }
    
    /**
     * Splits the database into its first {@code numTest} cases, for testing, and the rest, for
     * training.
     *
     * @param numTest number of cases to use as the test set
     * @return the resulting split containing test and training databases
     */
    public SplitSet generateFirstTestSet(int numTest) {
        List<Variable> listaVariables = caseDatabase.getVariables();
        int numVariables = listaVariables.size();
        int[][] cases = caseDatabase.getCases();
        //declare test and train cases
        int numTrain = numCases - numTest;
        int[][] test_cases = new int[numTest][numVariables];
        int[][] train_cases = new int[numTrain][numVariables];
        for (int i = 0; i < numTest; i++) {
            for (int j = 0; j < numVariables; j++) {
                test_cases[i][j] = cases[i][j];
            }
        }
        for (int i = 0; i < numTrain; i++) {
            for (int j = 0; j < numVariables; j++) {
                train_cases[i][j] = cases[i + numTest][j];
            }
        }
        CaseDatabase testDatabase = new CaseDatabase(listaVariables, test_cases);
        CaseDatabase trainDatabase = new CaseDatabase(listaVariables, train_cases);
        SplitSet splitSet = new SplitSet(testDatabase, trainDatabase);
        return splitSet;
        
    }
    
    /**
     * Splits the database into its last {@code numTest} cases, for testing, and the rest, for
     * training.
     *
     * @param numTest number of cases to use as the test set
     * @return the resulting split containing test and training databases
     */
    public SplitSet generateLastTestSet(int numTest) {
        List<Variable> listaVariables = caseDatabase.getVariables();
        int numVariables = listaVariables.size();
        int[][] cases = caseDatabase.getCases();
        //declare test and train cases
        int numTrain = numCases - numTest;
        int[][] test_cases = new int[numTest][numVariables];
        int[][] train_cases = new int[numTrain][numVariables];
        for (int i = 0; i < numTrain; i++) {
            for (int j = 0; j < numVariables; j++) {
                train_cases[i][j] = cases[i][j];
            }
        }
        for (int i = 0; i < numTest; i++) {
            for (int j = 0; j < numVariables; j++) {
                test_cases[i][j] = cases[numTrain + i][j];
            }
        }
        CaseDatabase testDatabase = new CaseDatabase(listaVariables, test_cases);
        CaseDatabase trainDatabase = new CaseDatabase(listaVariables, train_cases);
        SplitSet splitSet = new SplitSet(testDatabase, trainDatabase);
        return splitSet;
    }
    
    /**
     * Shuffles the cases and splits them into {@code K} folds whose sizes differ by at most one; for
     * each fold, the fold is the test set and the rest of the cases the training set.
     *
     * @param K number of folds
     *
     * @return array with K pairs of test-set and train-set
     * @throws IllegalArgumentException if {@code K} is less than 2 or greater than the number of cases
     */
    public SplitSet[] crossValidation(int K) {
        if (K < 2 || K > numCases) {
            throw new IllegalArgumentException(
                    "The number of folds (K=" + K + ") must be between 2 and the number of cases ("
                            + numCases + "), so that every fold has both test and training cases.");
        }
        SplitSet[] sets = new SplitSet[K];
        List<Variable> listaVariables = caseDatabase.getVariables();
        int numVariables = listaVariables.size();
        int n = numCases / K;
        int resto = numCases - n * K;
        int numTrainCases = 0;
        int numTestCases = 0;
        if (resto == 0) {
            numTestCases = n;
            numTrainCases = numCases - numTestCases;
        }
        int[][] cases = caseDatabase.getCases();
        //random index
        int[] random_index = getSample(numCases, numCases);
        // loop in k (folders)
        for (int k = 0; k < K; k++) {
            if (resto > 0) {
                numTestCases = (k < resto) ? (n + 1) : n;
                numTrainCases = numCases - numTestCases;
            }
            int[][] testCases = new int[numTestCases][numVariables];
            int[][] trainCases = new int[numTrainCases][numVariables];
            int ik_test_index = 0;
            int ik_train_index = 0;
            // split the loop in cases in three loops: before-test, test, after-test
            int indexStarsTest = (k < resto) ? (k * numTestCases) : (k * n + resto);
            int indexEndsTest = indexStarsTest + numTestCases;
            for (int i = 0; i < indexStarsTest; i++) {
                for (int j = 0; j < numVariables; j++) {
                    trainCases[ik_train_index][j] = cases[random_index[i]][j];
                }
                ik_train_index = ik_train_index + 1;
            }
            for (int i = indexStarsTest; i < indexEndsTest; i++) {
                for (int j = 0; j < numVariables; j++) {
                    testCases[ik_test_index][j] = cases[random_index[i]][j];
                }
                ik_test_index = ik_test_index + 1;
            }
            for (int i = indexEndsTest; i < numCases; i++) {
                for (int j = 0; j < numVariables; j++) {
                    trainCases[ik_train_index][j] = cases[random_index[i]][j];
                }
                ik_train_index = ik_train_index + 1;
            }
            //end loop for the numCases of k-fold
            CaseDatabase testDatabase = new CaseDatabase(listaVariables, testCases);
            CaseDatabase trainDatabase = new CaseDatabase(listaVariables, trainCases);
            sets[k] = new SplitSet(testDatabase, trainDatabase);
        }// look in k
        return sets;
    }
    
    /**
     * Draws {@code n} independent random samples of {@code m} cases each; for each sample, the
     * sample is the test set and the rest of the cases the training set.
     *
     * @param n number of samples
     * @param m sample size
     *
     * @return array with n pairs of test-set and train-set
     * @throws IllegalArgumentException if {@code n} is less than 1, or {@code m} is less than 1 or
     *                                  greater than the number of cases
     */
    public SplitSet[] multipleSamples(int n, int m) {
        if (n < 1) {
            throw new IllegalArgumentException("The number of samples (" + n + ") must be at least 1.");
        }
        if (m < 1 || m > numCases) {
            throw new IllegalArgumentException(
                    "The sample size (" + m + ") must be between 1 and the number of cases ("
                            + numCases + ").");
        }
        SplitSet[] sets = new SplitSet[n];
        List<Variable> listaVariables = caseDatabase.getVariables();
        int numVariables = listaVariables.size();
        int[][] cases = caseDatabase.getCases();
        int numTestCases = m;
        int numTrainCases = numCases - m;
        // loop in number of samples
        for (int isample = 0; isample < n; isample++) {
            int[][] testCases = new int[numTestCases][numVariables];
            int[][] trainCases = new int[numTrainCases][numVariables];
            int itest = 0;
            int itrain = 0;
            int[] random_index = getSplitSample(m, numCases);
            //loop in cases
            for (int i = 0; i < numCases; i++) {
                if (random_index[i] == 1) {
                    for (int j = 0; j < numVariables; j++) {
                        testCases[itest][j] = cases[i][j];
                    }
                    itest = itest + 1;
                } else {
                    for (int j = 0; j < numVariables; j++) {
                        trainCases[itrain][j] = cases[i][j];
                    }
                    itrain = itrain + 1;
                }
            }
            CaseDatabase testDatabase = new CaseDatabase(listaVariables, testCases);
            CaseDatabase trainDatabase = new CaseDatabase(listaVariables, trainCases);
            sets[isample] = new SplitSet(testDatabase, trainDatabase);
        }
        return sets;
    }
    
}
