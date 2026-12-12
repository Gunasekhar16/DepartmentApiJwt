package com.gunasekhar.departmentapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DepartmentManagementApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DepartmentManagementApiApplication.class, args);
    }
}
