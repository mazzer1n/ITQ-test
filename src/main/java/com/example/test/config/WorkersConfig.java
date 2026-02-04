package com.example.test.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.workers")
@Getter
@Setter
public class WorkersConfig {
    private int batchSize = 100;
    private long userId = 0;
    private long submitIntervalMs = 5000;
    private long approveIntervalMs = 5000;
}
