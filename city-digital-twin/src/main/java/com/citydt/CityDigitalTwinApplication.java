package com.citydt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class CityDigitalTwinApplication {

    public static void main(String[] args) {
        SpringApplication.run(CityDigitalTwinApplication.class, args);
    }
}
