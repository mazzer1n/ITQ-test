package com.example.test.generator;

import com.example.test.config.context.UserContext;
import com.example.test.dto.document.DocumentCreateDto;
import com.example.test.services.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.generator.count")
@Profile("generator")
public class GeneratorRunner implements CommandLineRunner {
    private final DocumentService documentService;
    private final UserContext userContext;
    private final GeneratorConfig generatorConfig;

    @Override
    public void run(String... args) {
        int n = generatorConfig.getCount();
        long userId = generatorConfig.getUserId();
        log.info("Будет создано: {} документов", n);
        long start = System.currentTimeMillis();
        userContext.setUserId(userId);
        try {
            for (int i = 0; i < n; i++) {
                documentService.create(new DocumentCreateDto("Документ " + (i + 1), "author-" + (i % 10)));
            }
            long time = System.currentTimeMillis() - start;
            log.info("Создание завершено: {} документов за {} мс", n, time);
        } finally {
            userContext.clear();
        }
        //System.exit(0);
    }
}
