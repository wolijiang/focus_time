package com.focustime;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.focustime.mapper")
public class FocusTimeApplication {

    public static void main(String[] args) {
        SpringApplication.run(FocusTimeApplication.class, args);
    }
}