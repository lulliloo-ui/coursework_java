package org.example;

import org.example.service.PollingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Проверяет, что Spring собирает все бины и пул создан с размером n из application.yml. */
@SpringBootTest
class ApplicationTests {

    @Autowired
    PollingService service;

    @Autowired
    ScheduledExecutorService pool;

    @Test
    void contextLoads() {
        assertFalse(service.status().running());
        assertEquals(3, ((ScheduledThreadPoolExecutor) pool).getCorePoolSize());
    }
}
