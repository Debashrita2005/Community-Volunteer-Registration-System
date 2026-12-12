package com.bcet.club;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the BCET Club & Event Management System.
 */
@SpringBootApplication
@EnableScheduling
public class BcetClubApplication {

    public static void main(String[] args) {
        SpringApplication.run(BcetClubApplication.class, args);
    }
}
