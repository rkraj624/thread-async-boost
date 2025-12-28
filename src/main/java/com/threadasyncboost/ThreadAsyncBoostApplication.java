package com.threadasyncboost;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ThreadAsyncBoostApplication {

    public static void main(String[] args) {
        SpringApplication.run(ThreadAsyncBoostApplication.class, args);
    }

}
