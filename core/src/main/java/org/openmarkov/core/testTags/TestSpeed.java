package org.openmarkov.core.testTags;

/**
 * Names of the JUnit tags that classify the tests by how long they take.
 */
public class TestSpeed {
    
    /**
     * Should be applied to test that takes less than 50 milliseconds to complete
     */
    public static final String FAST = "speed_fast";
    
    /**
     * Should be applied to test that takes at least 50 and less than 300 milliseconds to complete
     */
    public static final String MEDIUM = "speed_medium";
    
    /**
     * Should be applied to test that takes at least 300 milliseconds to complete
     */
    public static final String SLOW = "speed_slow";
}
