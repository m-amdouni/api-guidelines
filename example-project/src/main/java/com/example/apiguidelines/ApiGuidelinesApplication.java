package com.example.apiguidelines;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class ApiGuidelinesApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGuidelinesApplication.class, args);
    }
}
