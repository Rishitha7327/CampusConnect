package com.campusconnect;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CampusConnectApplication {

    public static void main(String[] args) {
        // All timestamps are stored and exchanged in UTC (matches the database design).
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(CampusConnectApplication.class, args);
    }
}
