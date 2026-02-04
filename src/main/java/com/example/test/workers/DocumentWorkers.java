package com.example.test.workers;

import com.example.test.config.WorkersConfig;
import com.example.test.config.context.UserContext;
import com.example.test.models.Document;
import com.example.test.models.enums.Status;
import com.example.test.repositories.DocumentRepository;
import com.example.test.services.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.workers.enabled", havingValue = "true", matchIfMissing = false)
public class DocumentWorkers {
    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final UserContext userContext;
    private final WorkersConfig workersConfig;

    @Scheduled(fixedDelayString = "${app.workers.submit-interval-ms:5000}")
    public void submitWorker() {
        int batchSize = workersConfig.getBatchSize();
        var page = documentRepository.findByStatus(Status.DRAFT, PageRequest.of(0, batchSize));
        List<Long> ids = page.getContent().stream()
                .map(Document::getId)
                .toList();
        if (ids.isEmpty()) return;
        userContext.setUserId(workersConfig.getUserId());
        try {
            var results = documentService.submitForApproval(ids);
            long success = results.stream().filter(r -> r.result() == com.example.test.dto.document.SubmitResult.SUCCESS).count();
            long failed = results.size() - success;
            log.info("SUBMIT-worker: обработано {} документов, успешно {}, конфликт/ошибка {}", ids.size(), success, failed);
        } catch (Exception e) {
            log.warn("SUBMIT-worker: ошибка пачки: {}", e.getMessage());
        } finally {
            userContext.clear();
        }
    }

    @Scheduled(fixedDelayString = "${app.workers.approve-interval-ms:5000}")
    public void approveWorker() {
        int batchSize = workersConfig.getBatchSize();
        var page = documentRepository.findByStatus(Status.SUBMITTED, PageRequest.of(0, batchSize));
        List<Long> ids = page.getContent().stream()
                .map(Document::getId)
                .toList();
        if (ids.isEmpty()) return;
        userContext.setUserId(workersConfig.getUserId());
        try {
            var results = documentService.approve(ids);
            long success = results.stream().filter(r -> r.result() == com.example.test.dto.document.SubmitResult.SUCCESS).count();
            long failed = results.size() - success;
            log.info("APPROVE-worker: обработано {} документов, успешно {}, конфликт/ошибка {}", ids.size(), success, failed);
        } catch (Exception e) {
            log.warn("APPROVE-worker: ошибка пачки: {}", e.getMessage());
        } finally {
            userContext.clear();
        }
    }
}
