package com.community.volunteer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main entry point for the Community Volunteer Registration System.
 */
@SpringBootApplication
@EnableScheduling
public class CommunityVolunteerApplication {

    public static void main(String[] args) {
        SpringApplication.run(CommunityVolunteerApplication.class, args);
    }
}
