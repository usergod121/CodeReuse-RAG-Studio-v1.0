package com.example.aicodehubbackend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan({"com.example.aicodehubbackend.user.mapper", "com.example.aicodehubbackend.workbench.mapper", "com.example.aicodehubbackend.asset.mapper", "com.example.aicodehubbackend.search.mapper", "com.example.aicodehubbackend.agent.adapt.mapper", "com.example.aicodehubbackend.dashboard.mapper"})
@SpringBootApplication
public class AiCodeHubBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiCodeHubBackendApplication.class, args);
    }

}
