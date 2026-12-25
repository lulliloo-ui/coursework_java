package org.example;

import org.example.config.PollingProperties;
import org.example.service.PollingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ApplicationTests {

    @Autowired
    PollingService service;

    @Autowired
    ScheduledExecutorService pool;

    @Autowired
    PollingProperties props;

    @Test
    void contextLoads() {
        assertNotNull(service);
        assertNotNull(pool);
        assertNotNull(props);
    }

    @Test
    void shouldNotBeRunningOnStartup() {
        assertFalse(service.status().running());
    }

    @Test
    void shouldReadConfigFromYaml() {
        assertEquals(3, props.getThreads());
        assertEquals(10, props.getIntervalSeconds());
        assertEquals("json", props.getFormat());
        assertEquals("data/results", props.getFilePath());
        assertFalse(props.isAppend());
        assertEquals(5, props.getLimit());
        assertFalse(props.getSources().isEmpty());
    }

    @Test
    void shouldCreatePoolWithCorrectSize() {
        ScheduledThreadPoolExecutor executor = (ScheduledThreadPoolExecutor) pool;
        assertEquals(3, executor.getCorePoolSize());
    }
}
