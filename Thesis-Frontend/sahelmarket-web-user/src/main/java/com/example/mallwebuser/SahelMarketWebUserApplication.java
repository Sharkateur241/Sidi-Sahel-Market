package com.example.mallwebuser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.example.mallwebuser.config.SahelMarketApiProperties;

@SpringBootApplication
@EnableConfigurationProperties(SahelMarketApiProperties.class)
public class SahelMarketWebUserApplication {
    public static void main(String[] args) {
        SpringApplication.run(SahelMarketWebUserApplication.class, args);
    }
}