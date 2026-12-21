package com.sprintsync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SprintSyncApplication {
    public static void main(String[] args) {
        SpringApplication.run(SprintSyncApplication.class, args);
    }
}
