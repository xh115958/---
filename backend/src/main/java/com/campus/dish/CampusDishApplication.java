package com.campus.dish;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.campus.dish.mapper")
public class CampusDishApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusDishApplication.class, args);
    }
}