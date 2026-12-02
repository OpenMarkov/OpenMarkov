package org.openmarkov.restTemplate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot application that starts the REST service of this module.
 */
@SpringBootApplication
public class Application {
    
    /**
     * Prints to the standard output an example object read from JSON with {@link Config#gson()}, then starts the
     * service.
     */
    public static void main(String[] args) {
        
        var res = Config.gson().fromJson("{\n" +
                                                 "    \"name\": \"Jorge\",\n" +
                                                 "    \"status\": \"Success\",\n" +
                                                 "    \"department\": {\n" +
                                                 "        \"name\": \"IT\",\n" +
                                                 "        \"number\": 15\n" +
                                                 "    }\n" +
                                                 "}", ExampleData.class);
        System.out.println(res);
        SpringApplication.run(Application.class, args);
    }
    
}