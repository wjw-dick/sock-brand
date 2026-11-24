package com.sockbrand;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class SockBrandApplication {
    public static void main(String[] args) {
        SpringApplication.run(SockBrandApplication.class, args);
    }
}
