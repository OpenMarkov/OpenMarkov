package org.openmarkov.java.debugTools;

import java.util.Arrays;
import java.util.function.Predicate;

/**
 * Conditions to use in conditional breakpoints while debugging.
 */
public class BreakpointTools {
    
    private static boolean isMet(Predicate<StackTraceElement> condition) {
        return Arrays.stream(Thread.currentThread().getStackTrace()).anyMatch(condition);
    }
    
    /**
     * Checks whether a method named {@code methodName}, of any class, is in the stack of the current thread.
     */
    public static boolean stackContainsMethod(String methodName) {
        return isMet(stack -> stack.getMethodName().equals(methodName));
    }
    
}
