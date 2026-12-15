package com.sam.evaluation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * Entry point of the Student Comprehensive Evaluation backend.
 * The default in-memory user is switched off because users come from the database.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class EvaluationApplication {

    public static void main(String[] args) {
        SpringApplication.run(EvaluationApplication.class, args);
    }
}
