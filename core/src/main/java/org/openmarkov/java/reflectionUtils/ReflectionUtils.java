package org.openmarkov.java.reflectionUtils;

import org.openmarkov.java.classUtils.ClassUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Objects;

/**
 * Reflection helpers.
 */
public class ReflectionUtils {
    /**
     * Where a field is read from: a class, for a static field, or an object, for a field of that object.
     */
    public sealed interface Source {
        /**
         * A class, whose static fields are read.
         */
        record StaticClass(Class<?> aClass) implements Source {
        }
        
        /**
         * An object, whose fields are read.
         */
        record Instance(Object object) implements Source {
        }
        
        private static Source of(Object object) {
            if (object instanceof Class<?> aClass) {
                return new StaticClass(aClass);
            }
            return new Instance(object);
        }
        
        private Class<?> getTargetClass() {
            return switch (this) {
                case Instance instance -> instance.object.getClass();
                case StaticClass staticClass -> staticClass.aClass;
            };
        }
        
        private Object getInstance() {
            return switch (this) {
                case Instance instance -> instance.object;
                case StaticClass staticClass -> null;
            };
        }
    }
    
    /**
     * Returns the value of the field {@code fieldName}, whatever its visibility, declared by the class of
     * {@code source} or by one of its ancestors. When {@code source} is a {@link Class}, the field is read as a
     * static field of that class.
     *
     * @throws NoSuchFieldException if neither the class nor its ancestors declare a field with that name.
     */
    public static <T> T forceGetField(Object source, String fieldName, Class<T> resType) throws ReflectiveOperationException {
        Source sourceElement = Source.of(source);
        ArrayList<Class<?>> classesOfSource = ClassUtils.extensionClassesOf(sourceElement.getTargetClass());
        classesOfSource.add(0, sourceElement.getTargetClass());
        Field field = classesOfSource
                .stream()
                .map(subclass -> {
                    try {
                        return subclass.getDeclaredField(fieldName);
                    } catch (NoSuchFieldException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .findFirst()
                // The declared family has the exact member for this case.
                .orElseThrow(() -> new NoSuchFieldException(
                        "the class " + sourceElement.getTargetClass().getName()
                                + " does not declare a field named '" + fieldName
                                + "', nor does any of its ancestors"));
        field.setAccessible(true);
        // The instance for an object, null for a static read from a class.
        return resType.cast(field.get(sourceElement.getInstance()));
    }
}
