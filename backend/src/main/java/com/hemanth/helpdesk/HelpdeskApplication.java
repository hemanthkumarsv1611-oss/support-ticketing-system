package com.hemanth.helpdesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Customer Support Ticketing System.
 *
 * A simplified version of the tools support centres run on: customers raise tickets,
 * agents work them within an SLA, and QA reviewers audit the closed ones.
 */
@SpringBootApplication
@EnableScheduling // runs the SLA monitor in the background
public class HelpdeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(HelpdeskApplication.class, args);
    }
}
