package com.example.test.generator;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.generator")
@Getter
@Setter
public class GeneratorConfig {
    private int count = 100;
    private long userId = 0;
}
