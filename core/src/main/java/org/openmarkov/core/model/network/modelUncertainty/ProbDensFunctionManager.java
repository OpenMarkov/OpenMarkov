/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.exception.UnrecoverableException;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleton registry of {@link ProbDensFunction} implementations. It indexes the classes annotated with
 * {@link ProbDensFunctionType} by name (and by univariate name) so that uncertain values can be created from the
 * textual descriptors stored in network files.
 */
public class ProbDensFunctionManager {
    
    /** The classes of all the functions, each one annotated with {@link ProbDensFunctionType}. */
    public static final List<Class<? extends ProbDensFunction>> PROB_DENS_FUNCTION_CLASSES = List.of(
            BetaAlphaNFunction.class,
            BetaFunction.class,
            ComplementFunction.class,
            DirichletFunction.class,
            ExactFunction.class,
            ExponentialFunction.class,
            GammaFunction.class,
            GammamvFunction.class,
            LogNormalFunction.class,
            NormalFunction.class,
            NormalMuStandard.class,
            RangeFunction.class,
            TriangularFunction.class
    );
    
    private static final ProbDensFunctionManager INSTANCE = new ProbDensFunctionManager();
    private final Map<String, Class<? extends ProbDensFunction>> probDensFunctions;
    
    //For Univariate
    private final Map<String, List<String[]>> probDensParametrizations;
    
    private ProbDensFunctionManager() {
        this(PROB_DENS_FUNCTION_CLASSES);
    }
    
    /**
     * A registry of {@code classes}.
     *
     * @throws IllegalStateException if two of them have the same name, or the same univariate name and parameters
     */
    ProbDensFunctionManager(List<Class<? extends ProbDensFunction>> classes) {
        this.probDensFunctions = new HashMap<>();
        this.probDensParametrizations = new HashMap<>();
        classes.forEach(plugin->{
            ProbDensFunctionType annotation = plugin.getAnnotation(ProbDensFunctionType.class);
            Class<? extends ProbDensFunction> other = probDensFunctions.putIfAbsent(annotation.name(), plugin);
            if (other != null) {
                throw new IllegalStateException("The distributions " + other.getName() + " and " + plugin.getName()
                                                + " have the same name, " + annotation.name());
            }
            //For Univariate
            String univariateName = annotation.univariateName();
            String name = annotation.name();
            if (univariateName.equals("default"))
                univariateName = name;
            String[] parametersNames = annotation.parameters();
            String parametersNamesConcat = parametersNames[0];
            for (int i = 1; i < parametersNames.length; i++) {
                parametersNamesConcat += ", " + parametersNames[i];
            }
            String[] parametrizationData = new String[]{parametersNamesConcat, name};
            if (probDensParametrizations.containsKey(univariateName)) {
                List<String[]> parametersList = probDensParametrizations.get(univariateName);
                for (String[] parametrization : parametersList) {
                    if (parametrization[0].equals(parametersNamesConcat)) {
                        throw new IllegalStateException("The distributions " + parametrization[1] + " and " + name
                                                        + " are both " + univariateName + " with parameters "
                                                        + parametersNamesConcat);
                    }
                }
                parametersList.add(parametrizationData);
            } else {
                List<String[]> parametersList = new ArrayList<String[]>();
                parametersList.add(parametrizationData);
                probDensParametrizations.put(univariateName, parametersList);
            }
        });
    }
    
    // Methods
    
    /**
     * Singleton pattern.
     *
     * @return The unique instance.
     */
    public static ProbDensFunctionManager getUniqueInstance() {
        return INSTANCE;
    }
    
    //For Univariate
    /** Returns the names of all the registered functions. */
    public List<String> getValidProbDensFunctionsAsString() {
        List<String> validFunctions = new ArrayList<>(probDensFunctions.keySet());
        return validFunctions;
    }
    
    /**
     * Returns the univariate names of the registered functions; a function with no univariate name counts under its
     * own name.
     */
    public List<String> getDistributions() {
        List<String> distributions = new ArrayList<>(probDensParametrizations.keySet());
        return distributions;
        
    }
    
    /**
     * Returns, for each function registered under {@code univariateName}, a pair made of the names of its parameters
     * joined by ", " and the name of the function; {@code null} if no function has that univariate name.
     */
    public List<String[]> getParametrizations(String univariateName) {
        return probDensParametrizations.get(univariateName);
    }
    
    /**
     * Returns the name of the function registered under {@code univariateName} whose parameter names, joined by ", ",
     * are {@code parametrization}, or an empty string if there is none.
     *
     * @throws NullPointerException if no function has that univariate name
     */
    public String getDistributionName(String univariateName, String parametrization) {
        String name = "";
        List<String[]> parametrizationList = probDensParametrizations.get(univariateName);
        for (String[] p : parametrizationList) {
            if (p[0].equals(parametrization)) {
                name = p[1];
                break;
            }
        }
        return name;
    }
    
    /**
     * @param functionName Name of the function
     * @return the class registered under that name, or {@code null} if there is none
     */
    @SuppressWarnings("unchecked") public Class<? extends ProbDensFunction> getProbDensFunctionClass(
            String functionName) {
        return probDensFunctions.get(functionName);
    }
    
    /**
     * Returns the class of the function registered under {@code univariateName} with that parametrization (see
     * {@link #getDistributionName}), or {@code null} if there is none.
     *
     * @throws NullPointerException if no function has that univariate name
     */
    public Class<? extends ProbDensFunction> getProbDensFunctionClass(String univariateName, String parametrization) {
        
        return getProbDensFunctionClass(getDistributionName(univariateName, parametrization));
    }
    
    
    /**
     * Returns the names of the functions valid for probabilities, when {@code isChance}, or for numeric values
     * otherwise.
     */
    public List<String> getValidProbDensFunctionsAsString(boolean isChance) {
        List<String> validFunctions = new ArrayList<>();
        for (String functionName : probDensFunctions.keySet()) {
            Class<?> functionClass = probDensFunctions.get(functionName);
            ProbDensFunctionType annotation = functionClass.getAnnotation(ProbDensFunctionType.class);
            if ((annotation.isValidForNumeric() && !isChance) || (annotation.isValidForProbabilities() && isChance)) {
                validFunctions.add(functionName);
            }
        }
        return validFunctions;
    }
    
    /**
     * Returns the classes of the functions valid for probabilities, when {@code isChance}, or for numeric values
     * otherwise.
     */
    public List<Class<? extends ProbDensFunction>> getValidProbDensFunctions(boolean isChance) {
        List<Class<? extends ProbDensFunction>> validFunctions = new ArrayList<>();
        for (var functionClass : probDensFunctions.values()) {
            ProbDensFunctionType annotation = functionClass.getAnnotation(ProbDensFunctionType.class);
            if ((annotation.isValidForNumeric() && !isChance) || (annotation.isValidForProbabilities() && isChance)) {
                validFunctions.add(functionClass);
            }
        }
        return validFunctions;
    }
    
    public ProbDensFunctionType info(Class<? extends ProbDensFunction> probDensFunctionClass) {
        return probDensFunctionClass.getAnnotation(ProbDensFunctionType.class);
    }
    
    
    
    /** Returns the names of the functions valid for probabilities or for numeric values. */
    public List<String> getDESValidProbDensFunctions() {
        List<String> validFunctions = new ArrayList<>();
        for (String functionName : probDensFunctions.keySet()) {
            Class<?> functionClass = probDensFunctions.get(functionName);
            ProbDensFunctionType annotation = functionClass.getAnnotation(ProbDensFunctionType.class);
            if ((annotation.isValidForNumeric()) || (annotation.isValidForProbabilities())) {
                validFunctions.add(functionName);
            }
        }
        return validFunctions;
    }
    
    /**
     * Returns the names of the parameters of the function registered under {@code functionName}.
     *
     * @throws NullPointerException if no function has that name
     */
    public String[] getParameters(String functionName) {
        Class<? extends ProbDensFunction> functionClass = probDensFunctions.get(functionName);
        ProbDensFunctionType annotation = functionClass.getAnnotation(ProbDensFunctionType.class);
        return annotation.parameters();
    }
    
    /**
     * Returns a new instance of the function registered under {@code functionName}, with the given parameters.
     *
     * @throws NullPointerException  if no function has that name
     * @throws UnrecoverableException if the class of the function cannot be instantiated
     */
    public ProbDensFunction newInstance(String functionName, double[] parameters) {
        Class<? extends ProbDensFunction> probDensFunctionClass = probDensFunctions.get(functionName);
        try {
            ProbDensFunction newInstance = probDensFunctionClass.getDeclaredConstructor().newInstance();
            newInstance.setParameters(parameters);
            return newInstance;
        } catch (InstantiationException | IllegalAccessException | IllegalArgumentException |
                 InvocationTargetException | NoSuchMethodException | SecurityException e) {
            throw new UnrecoverableException(e);
        }
    }
    
}
