package com.example.bookrecservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BookRecServiceApplication {

    static void main(String[] args) {
        SpringApplication.run(BookRecServiceApplication.class, args);
    }

}
