package com.formbuilder;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FormBuilderApplication {
    public static void main(String[] args) {
        SpringApplication.run(FormBuilderApplication.class, args);
    }
}
