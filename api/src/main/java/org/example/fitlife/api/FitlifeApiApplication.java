package org.example.fitlife.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FitlifeApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(FitlifeApiApplication.class, args);
    }
}
