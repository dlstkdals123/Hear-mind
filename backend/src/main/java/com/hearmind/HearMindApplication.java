package com.hearmind;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class HearMindApplication {

    public static void main(String[] args) {
        SpringApplication.run(HearMindApplication.class, args);
    }
}
