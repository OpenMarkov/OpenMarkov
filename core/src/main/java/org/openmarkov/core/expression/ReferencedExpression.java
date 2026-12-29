package org.openmarkov.core.expression;

import java.math.BigDecimal;
import net.sourceforge.jeval.EvaluationConstants;
import net.sourceforge.jeval.EvaluationException;
import net.sourceforge.jeval.Evaluator;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.java.regexUtils.SplitByRegex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The difference between a normal expression (A {@link String}) and a ReferencedExpression is that the latter
 * holds references to the variables that are used in the expression.
 */
public class ReferencedExpression<T> {
    private static final Pattern EXTRACT_VARIABLE_PATTERN = Pattern.compile("\\{([^\\{]+?)\\}");
    /** The functions of jeval, only read: an evaluator that loads its own ones takes longer than most expressions. */
    private static final Map<?, ?> JEVAL_FUNCTIONS = new Evaluator().getFunctions();
    private final Function<T, String> stringifyReference;
    private final List<? extends ExpressionContent<T>> contents;
    private final Function<T, @Nullable String> resolveToJEval;
    
    /**
     * Parses {@code expression}: each name between braces, such as {@code {Age}}, that is a key of {@code references}
     * becomes a reference to its value, and everything else is kept as text.
     *
     * @param stringifyReference gives the name with which a reference is written and looked up
     * @param resolveToJEval     gives the value of a reference for which none is given, or {@code null} if it has none
     */
    public ReferencedExpression(Map<String, T> references, String expression, Function<T, String> stringifyReference, Function<T, @Nullable String> resolveToJEval) {
        this.stringifyReference = stringifyReference;
        this.resolveToJEval = resolveToJEval;
        var allRanges = SplitByRegex.splitAll(EXTRACT_VARIABLE_PATTERN, expression);
        this.contents = allRanges
                .stream()
                .map(subString -> {
                    Matcher matcher = EXTRACT_VARIABLE_PATTERN.matcher(subString);
                    if (!matcher.find()) {
                        return new ExpressionContent.UnparsedExpression<T>(subString);
                    }
                    if (!references.containsKey(matcher.group(1))) {
                        return new ExpressionContent.UnparsedExpression<T>(subString);
                    }
                    return new ExpressionContent.VariableReference<T>(references.get(matcher.group(1)));
                }).toList();
    }
    
    /**
     * Returns the expression as text, with each reference written as its current name between braces.
     */
    public final String asStringExpression() {
        return contents.stream()
            .map(expressionContent -> switch ((ExpressionContent<T>) expressionContent) {
                case ExpressionContent.VariableReference<T> vr -> 
                        "{" + this.stringifyReference.apply(vr.reference()) + "}";
                case ExpressionContent.UnparsedExpression<T> ue -> 
                        ue.unparsed();
            }).collect(Collectors.joining());
    }
    
    /**
     * Returns the expression with each reference replaced by its value: the one {@code variablesValues} gives for it
     * or, failing that, for a reference of the same name; otherwise the one given by {@code resolveToJEval}.
     *
     * @throws NonProjectablePotentialException.CannotResolveVariable if a reference has no value.
     */
    public final String processedExpression(Map<T, String> variablesValues) throws NonProjectablePotentialException.CannotResolveVariable {
        var variableResolver = new VariableResolver<T>(this, variablesValues);
        StringBuilder resolved = new StringBuilder();
        for (ExpressionContent<T> expressionContent : this.contents) {
            resolved.append(expressionContent.resolve(variableResolver));
        }
        return resolved.toString();
    }
    
    public List<T> references() {
        List<T> refs = new ArrayList<>();
        for (ExpressionContent<T> content : contents) {
            if (content instanceof ExpressionContent.VariableReference<T> vr) {
                refs.add(vr.reference());
            }
        }
        return refs;
    }
    
    sealed interface ExpressionContent<T> {
        record VariableReference<T>(T reference) implements ExpressionContent<T> {
            @Override public String resolve(VariableResolver<T> variableResolver) throws NonProjectablePotentialException.CannotResolveVariable {
                if (variableResolver.constantsFromValue.containsKey(reference)) {
                    return variableResolver.constantsFromValue.get(reference);
                }
                String variableName = variableResolver.referencedExpression.stringifyReference.apply(reference);
                if (variableResolver.constantsFromName.containsKey(variableName)) {
                    return variableResolver.constantsFromName.get(variableName);
                }
                String inlineResolve = variableResolver.referencedExpression.resolveToJEval.apply(reference);
                if (inlineResolve != null) {
                    return inlineResolve;
                }
                throw new NonProjectablePotentialException.CannotResolveVariable(variableName);
            }
        }
        
        record UnparsedExpression<T>(String unparsed) implements ExpressionContent<T> {
            @Override public String resolve(VariableResolver<T> variableResolver) {
                return unparsed;
            }
        }
        
        String resolve(VariableResolver<T> variableResolver) throws NonProjectablePotentialException.CannotResolveVariable;
        
    }
    
    @Override public String toString() {
        return this.asStringExpression();
    }
    
    /**
     * @return the number as jeval reads it: without scientific notation, which jeval rejects when
     * the exponent has a sign, as in 1.0E-4
     */
    public static String toExpression(double value) {
        return Double.isFinite(value) ? BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
                : String.valueOf(value);
    }

    /**
     * Returns the value that jeval computes for the expression, with the references replaced as in
     * {@link #processedExpression(Map)}.
     *
     * @throws NonProjectablePotentialException.CannotEvaluate if jeval cannot evaluate it, or the result is a number
     * that is not finite.
     * @throws NonProjectablePotentialException.CannotResolveVariable if a reference has no value.
     */
    public String evaluateWith(Map<T, String> variablesValues) throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
        String processedExpression = this.processedExpression(variablesValues);
        String result;
        try {
            Evaluator evaluator = new Evaluator(EvaluationConstants.SINGLE_QUOTE, true, false, false, true);
            evaluator.setFunctions(JEVAL_FUNCTIONS);
            result = evaluator.evaluate(processedExpression);
        } catch (EvaluationException e) {
            throw new NonProjectablePotentialException.CannotEvaluate(processedExpression, e);
        }
        // jeval answers a division by zero with the string "Infinity" instead of failing, and the
        // callers parse the result straight into a potential. Only numbers are checked.
        try {
            if (!Double.isFinite(Double.parseDouble(result))) {
                throw new NonProjectablePotentialException.CannotEvaluate(
                        processedExpression + " = " + result, null);
            }
        } catch (NumberFormatException notANumber) {
            // A non-numeric result is legitimate; finiteness only applies to numbers.
        }
        return result;
    }
    
    /**
     * Checks whether every reference has a value and jeval can evaluate the result. Unlike
     * {@link #evaluateWith(Map)}, it accepts a result that is not finite.
     */
    public boolean isEvaluable(Map<T, String> variablesValues) {
        try {
            String processedExpression = this.processedExpression(variablesValues);
            new net.sourceforge.jeval.Evaluator().evaluate(processedExpression);
            return true;
        } catch (EvaluationException | NonProjectablePotentialException.CannotResolveVariable e) {
            return false;
        }
    }
    
    record VariableResolver<T>(ReferencedExpression<T> referencedExpression, Map<T, String> constantsFromValue,
                               Map<String, String> constantsFromName) {
        public VariableResolver(ReferencedExpression<T> referencedExpression, Map<T, String> constantsFromValue) {
            this(referencedExpression, constantsFromValue, resolveConstantsFromName(referencedExpression, constantsFromValue));
        }
        
        private static <T> Map<String, String> resolveConstantsFromName(ReferencedExpression<T> referencedExpression, Map<T, String> constantsFromValue) {
            HashMap<String, String> constantsFromName = new HashMap<>();
            for (Map.Entry<T, String> entry : constantsFromValue.entrySet()) {
                String name = referencedExpression.stringifyReference.apply(entry.getKey());
                if (!constantsFromName.containsKey(name)) {
                    constantsFromName.put(name, entry.getValue());
                }
            }
            return constantsFromName;
        }
    }
}
