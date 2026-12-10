package org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction;


import org.apache.commons.collections4.map.MultiKeyMap;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionWithKnownInverseCDF;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry and factory of the probability density functions annotated with {@link ParametrizedFunctionType},
 * indexed by distribution name and parametrization name.
 *
 * @author cmyago
 * @version 1
 */
public class ParametrizedFunctionManager {

    /** The classes of all the parametrized functions, each one annotated with {@link ParametrizedFunctionType}. */
    public static final List<Class<?>> PARAMETRIZED_FUNCTION_CLASSES = List.of(
            ExactFunctionNu.class,
            ExponentialFunctionLambda.class,
            ExponentialFunctionProbability.class,
            GompertzFunctionShapeRate.class,
            IndicatorProbTte.class,
            NormalFunctionMeanSd.class,
            TruncNormalFunctionMeanSd.class,
            UniformFunctionMinMax.class,
            WeibullFunctionBShape.class,
            WeibullFunctionScaleShape.class
    );

    /**
     * Singleton
     */
    private static final ParametrizedFunctionManager instance = new ParametrizedFunctionManager();
    
    /**
     * Map associating a parametrized function with its class
     */
    private final MultiKeyMap parametrizedClasses;

    /**
     * Map associating parametrized functions with its parameters
     */

    private final MultiKeyMap parametrizationParameters;

    /**
     * Map associating a ProbDensFunction with its parametrized functions
     */
    private final Map<String, List<String>> distributionsMap;


    private ParametrizedFunctionManager() {
        this(PARAMETRIZED_FUNCTION_CLASSES);
    }

    /**
     * A registry of {@code plugins}.
     *
     * @throws IllegalStateException if two of them have the same distribution and parametrization
     */
    ParametrizedFunctionManager(List<Class<?>> plugins) {
        //Classes
        this.parametrizedClasses = new MultiKeyMap();
        //Mapping distribution-parametrizations
        this.distributionsMap = new HashMap<>();

        //Mapping parametrization-parameter
        this.parametrizationParameters = new MultiKeyMap();

        for (Class<?> plugin : plugins) {
            //TODO Exceptions managing
            ParametrizedFunctionType annotation = plugin.getAnnotation(ParametrizedFunctionType.class);
            if (parametrizedClasses.containsKey(annotation.distributionName(), annotation.parametrizationName())) {
                throw new IllegalStateException("The distributions "
                        + ((Class<?>) parametrizedClasses.get(annotation.distributionName(),
                                                              annotation.parametrizationName())).getName()
                        + " and " + plugin.getName() + " are both " + annotation.distributionName() + " with "
                        + annotation.parametrizationName());
            }
            //Add class
            parametrizedClasses.put(annotation.distributionName(), annotation.parametrizationName(), plugin);
            //Add parametrizaion
            parametrizationParameters.put(annotation.distributionName(), annotation.parametrizationName(), Arrays.asList(annotation.parameters()));
            //Add to distribution-parametrization mapping
            //If there is the first parametrization of a distirbution
            if (!distributionsMap.containsKey(annotation.distributionName())) {
                distributionsMap.put(annotation.distributionName(), new ArrayList<String>());
            }
            distributionsMap.get(annotation.distributionName()).add(annotation.parametrizationName());

        }
    }

    // Methods

    /**
     * Singleton pattern.
     *
     * @return The unique instance.
     */
    public static ParametrizedFunctionManager getUniqueInstance() {
        return instance;
    }


    /**
     * Returns the class correspondent which these distributionName and parametrizationName
     *
     * @param distributionName    -name of the distribution
     * @param parametrizationName - name of the parametrized function
     * @return the class correspondent which these distributionName and parametrizationName, or {@code null} if there
     * is none
     */
    public Class<ProbDensFunctionWithKnownInverseCDF> getParametrizedClass(String distributionName, String parametrizationName) {
        return (Class<ProbDensFunctionWithKnownInverseCDF>) parametrizedClasses.get(distributionName, parametrizationName);
    }

    /**
     * Returns the names of the parameters of a parametrization
     *
     * @param distributionName    name of the distribution
     * @param parametrizationName - name of the parametrized function
     * @return a list with the names of the parameters, or {@code null} if there is no such parametrization
     */
    public List<String> getParameters(String distributionName, String parametrizationName) {

        return (List<String>) parametrizationParameters.get(distributionName, parametrizationName);

    }


    /**
     * Returns a new instance, built with its no-argument constructor, of the ProbDensFunction given by its
     * distributionName and parametrizationName, or {@code null} if it cannot be built.
     *
     * @param distributionName    name of the distribution
     * @param parametrizationName name of the parametrization
     * @throws NullPointerException if no function has that distribution and parametrization
     */

    public ProbDensFunction newInstance(String distributionName, String parametrizationName) {
        Class<?> probDensFunctionClass = (Class<?>) parametrizedClasses.get(distributionName, parametrizationName);
        ProbDensFunction newInstance = null;
        try {
            newInstance = (ProbDensFunction) probDensFunctionClass.getDeclaredConstructor().newInstance();
        } catch (InstantiationException | IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            e.printStackTrace();
        }
        return newInstance;
    }

    /**
     * Returns the map associating ProbDensFunction with its parametrizations
     *
     * @return Map associating ProbDensFunction with its parametrizations
     */
    public Map<String, List<String>> getDistributionsMap() {
        return distributionsMap;
    }





}
