package org.openmarkov.restTemplate;

/**
 * Example body of the requests and responses of {@link SimpleController}: a name, a status and a department.
 */
public class ExampleData {
    public String name;
    public String status;
    public Department department;
    
    /** Department of an {@link ExampleData}: a name and a number. */
    public static class Department {
        public String name;
        public int number;
    }
    
}