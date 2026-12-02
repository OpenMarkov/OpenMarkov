package org.openmarkov.restTemplate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.GsonHttpMessageConverter;

/**
 * Spring configuration that makes the REST service read and write JSON with Gson.
 */
@Configuration
public class Config {

    /**
     * Returns a new JSON reader and writer for this service: it indents what it writes and accepts only strict JSON.
     * A field missing from the JSON keeps its initial value, and an unknown field is ignored.
     */
    @Bean
    public static Gson gson() {
        return new GsonBuilder()
                .setPrettyPrinting()
                .setStrictness(Strictness.STRICT)
                .create();
    }

    /** Returns the converter that makes Spring read the request bodies and write the responses with {@code gson}. */
    @Bean
    public static GsonHttpMessageConverter gsonHttpMessageConverter(Gson gson) {
        GsonHttpMessageConverter converter = new GsonHttpMessageConverter();
        converter.setGson(gson);
        return converter;
    }
}
