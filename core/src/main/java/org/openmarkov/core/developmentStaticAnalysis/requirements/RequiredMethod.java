package org.openmarkov.core.developmentStaticAnalysis.requirements;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * A method required by {@link ImplementationRequirements}, given by its name, the types of its parameters, its return
 * type and its kind. A return type of {@link SelfClass} stands for the class being checked.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RequiredMethod {
    String methodName();
    
    Class[] parameters() default {};
    
    Class returnType() default void.class;
    
    MethodKind methodKind() default MethodKind.Instance;
    
    /**
     * Whether the required method is an instance method, a static method or an abstract method.
     */
    enum MethodKind {
        Instance,
        Static,
        Abstract;
        
        public boolean is(Method method) {
            final boolean isStatic = Modifier.isStatic(method.getModifiers());
            final boolean isAbstract = Modifier.isAbstract(method.getModifiers());
            return switch (this) {
                case Instance -> !isStatic && !isAbstract;
                case Static -> isStatic && !isAbstract;
                case Abstract -> !isStatic && isAbstract;
            };
        }
        
        /**
         * Returns the modifier written before the method in messages: nothing, {@code "static "} or
         * {@code "abstract "}.
         */
        public String stringifyForMethodTitle() {
            return switch (this) {
                case Instance -> "";
                case Static -> "static ";
                case Abstract -> "abstract ";
            };
        }
    }
}
