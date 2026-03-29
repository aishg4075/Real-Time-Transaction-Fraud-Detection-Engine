package com.frauddetect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FraudDetectApplication {

    public static void main(String[] args) {
        SpringApplication.run(FraudDetectApplication.class, args);
    }
}
