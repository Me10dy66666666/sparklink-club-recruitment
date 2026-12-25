package com.sparklink.recruit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SparklinkApplication {

    public static void main(String[] args) {
        SpringApplication.run(SparklinkApplication.class, args);
    }
}
