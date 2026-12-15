package com.dorm.snack;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.dorm.snack.mapper")
@EnableScheduling
public class SnackCabinetApplication {

    public static void main(String[] args) {
        SpringApplication.run(SnackCabinetApplication.class, args);
    }
}
