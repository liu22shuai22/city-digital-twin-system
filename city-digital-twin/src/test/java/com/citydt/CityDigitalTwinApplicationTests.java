package com.citydt;

import com.citydt.controller.HealthController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class CityDigitalTwinApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private HealthController healthController;

    @Test
    void contextLoads() {
        assertNotNull(applicationContext);
    }

    @Test
    void healthControllerExists() {
        assertNotNull(healthController);
    }

    @Test
    void healthReturnsOk() {
        assertEquals("OK", healthController.health());
    }
}
