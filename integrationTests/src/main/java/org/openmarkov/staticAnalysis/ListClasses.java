package org.openmarkov.staticAnalysis;

import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.plugin.PluginSearch;

import java.util.Comparator;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Program that prints, numbered and sorted by name, every checked exception class among all the classes: those that
 * extend {@link Exception} but not {@link RuntimeException}.
 */
public class ListClasses {
    
    public static void main(String[] args) {
        AtomicInteger index = new AtomicInteger();
        
        PluginSearch.full()
                    .extending(Exception.class)
                    .filter(exceptionClass -> !RuntimeException.class.isAssignableFrom(exceptionClass))
                    .stream()
                    .sorted(Comparator.comparing(Class::getName))
                    .forEach(classToPrint -> System.out.println(index.incrementAndGet() + " - " + classToPrint.getName()));
    }
    
}
