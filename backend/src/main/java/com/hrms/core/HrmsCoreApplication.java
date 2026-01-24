package com.hrms.core;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan({
    "com.hrms.core.auth.mapper",
    "com.hrms.core.department.mapper",
    "com.hrms.core.position.mapper",
    "com.hrms.core.employee.mapper",
    "com.hrms.core.employeeevent.mapper"
})
public class HrmsCoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(HrmsCoreApplication.class, args);
    }
}