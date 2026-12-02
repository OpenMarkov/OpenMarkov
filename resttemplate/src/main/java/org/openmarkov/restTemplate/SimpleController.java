package org.openmarkov.restTemplate;

import org.springframework.web.bind.annotation.*;

/**
 * Example REST controller of the service: a greeting and two operations that return the {@link ExampleData} they
 * receive, changed.
 */
@RestController
public class SimpleController {
    
    @GetMapping("/hello")
    public String helloWorld() {
        return "Hello, World!";
    }
    
    /**
     * Returns the body received with {@code " (Edited)"} added to its name, its status set to {@code "Success"} and,
     * if it has no department, a department named {@code "IT"} with number 15.
     */
    @PostMapping("/doSomething")
    public ExampleData postExample(@RequestBody ExampleData input) {
        input.name += " (Edited)";
        input.status = "Success";
        if (input.department == null) {
            ExampleData.Department newDepartment = new ExampleData.Department();
            newDepartment.name = "IT";
            newDepartment.number = 15;
            input.department = newDepartment;
        }
        ;
        return input;
    }
    
    /**
     * Returns the body received with the number of its department set to {@code newDeptNo}; if it has no department,
     * one named {@code "IT"} is added first.
     */
    @PostMapping("/changeDepartmentNumber/{newDeptNo}")
    public ExampleData uriArgumentExample(@PathVariable int newDeptNo, @RequestBody ExampleData input) {
        if (input.department == null) {
            ExampleData.Department newDepartment = new ExampleData.Department();
            newDepartment.name = "IT";
            newDepartment.number = 0;
            input.department = newDepartment;
        }
        ;
        input.department.number = newDeptNo;
        return input;
    }
    
    
}