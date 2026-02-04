package com.example.test.services;

import com.example.test.config.context.UserContext;
import com.example.test.dto.document.*;
import com.example.test.dto.history.HistoryDto;
import com.example.test.models.Document;
import com.example.test.models.History;
import com.example.test.models.Registry;
import com.example.test.models.enums.Actions;
import com.example.test.models.enums.Status;
import com.example.test.repositories.DocumentRepository;
import com.example.test.repositories.HistoryRepositories;
import com.example.test.repositories.RegistryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentService {
    private static final int MIN_IDS = 1;
    private static final int MAX_IDS = 1000;

    private final DocumentRepository repository;
    private final HistoryRepositories historyRepositories;
    private final RegistryRepository registryRepository;
    private final UserContext userContext;
    private final TransactionTemplate transactionTemplate;

    @Transactional
    public DocumentListItemDto create(DocumentCreateDto dto) {
        userContext.getUserId();
        var document = Document.builder()
                .author(dto.author())
                .name(dto.name())
                .status(Status.DRAFT)
                .build();

        document = repository.save(document);
        return DocumentListItemDto.from(document);
    }

    public Page<DocumentListItemDto> search(Status status, String author, LocalDateTime dateFrom, LocalDateTime dateTo, Pageable pageable) {
        Specification<Document> spec = buildSearchSpec(status, author, dateFrom, dateTo);
        return repository.findAll(spec, pageable).map(DocumentListItemDto::from);
    }

    public List<DocumentHistoryDto> get(List<Long> ids) {
        var historiesMap = repository.getHistoriesByDocumentIds(ids).stream()
                .collect(Collectors.groupingBy(HistoryDto::getDocumentId));

        return repository.findAllByIdIn(ids).stream()
                .map(x -> DocumentHistoryDto.builder()
                        .author(x.getAuthor())
                        .status(x.getStatus())
                        .name(x.getName())
                        .createdAt(x.getCreatedAt())
                        .histories(historiesMap.get(x.getId()))
                        .build())
                .toList();
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public List<SubmitForApprovalItemResultDto> submitForApproval(List<Long> ids) {
        return changeStatusBatch(ids, Status.DRAFT, Status.SUBMITTED, Actions.SUBMIT,
                "Документ отправлен на согласование", false);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public List<SubmitForApprovalItemResultDto> approve(List<Long> ids) {
        return changeStatusBatch(ids, Status.SUBMITTED, Status.APPROVED, Actions.APPROVE,
                "Документ утверждён", true);
    }

    public ConcurrentApprovalResultDto runConcurrentApproval(Long documentId, int threads, int attempts) {
        long userId = userContext.getUserId();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<Future<SubmitResult>> futures = new ArrayList<>();
            for (int i = 0; i < threads * attempts; i++) {
                futures.add(executor.submit(() -> {
                    userContext.setUserId(userId);
                    try {
                        List<SubmitForApprovalItemResultDto> results = approve(List.of(documentId));
                        return results.isEmpty() ? SubmitResult.NOT_FOUND : results.get(0).result();
                    } finally {
                        userContext.clear();
                    }
                }));
            }
            int successCount = 0;
            int conflictOrErrorCount = 0;
            for (Future<SubmitResult> f : futures) {
                try {
                    SubmitResult r = f.get();
                    if (r == SubmitResult.SUCCESS) successCount++;
                    else conflictOrErrorCount++;
                } catch (Exception e) {
                    conflictOrErrorCount++;
                }
            }
            Status finalStatus = repository.findById(documentId)
                    .map(Document::getStatus)
                    .orElse(null);
            return ConcurrentApprovalResultDto.builder()
                    .successCount(successCount)
                    .conflictOrErrorCount(conflictOrErrorCount)
                    .finalDocumentStatus(finalStatus)
                    .build();
        } finally {
            executor.shutdown();
        }
    }

    private List<SubmitForApprovalItemResultDto> changeStatusBatch(List<Long> ids,
                                                                   Status currentStatus,
                                                                   Status targetStatus,
                                                                   Actions action,
                                                                   String historyDescription,
                                                                   boolean writeToRegistry) {
        if (ids == null || ids.size() < MIN_IDS || ids.size() > MAX_IDS) {
            throw new IllegalArgumentException("Список id должен содержать от " + MIN_IDS + " до " + MAX_IDS + " элементов");
        }
        Map<Long, Document> map = repository.findAllByIdIn(ids.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(Document::getId, Function.identity()));

        List<SubmitForApprovalItemResultDto> results = new ArrayList<>(ids.size());
        long userId = userContext.getUserId();

        for (Long id : ids) {
            Document doc = map.get(id);
            if (doc == null) {
                results.add(new SubmitForApprovalItemResultDto(id, SubmitResult.NOT_FOUND));
                continue;
            }
            if (doc.getStatus() != currentStatus) {
                results.add(new SubmitForApprovalItemResultDto(id, SubmitResult.CONFLICT));
                continue;
            }
            try {
                SubmitForApprovalItemResultDto result = transactionTemplate.execute(status ->
                        processStatusChange(doc, userId, currentStatus, targetStatus, action, historyDescription, writeToRegistry));
                results.add(result);
            } catch (Exception e) {
                if (writeToRegistry) {
                    results.add(new SubmitForApprovalItemResultDto(id, SubmitResult.REGISTRY_ERROR));
                } else {
                    throw e;
                }
            }
        }
        return results;
    }

    private SubmitForApprovalItemResultDto processStatusChange(Document doc,
                                                               long userId,
                                                               Status currentStatus,
                                                               Status targetStatus,
                                                               Actions action,
                                                               String historyDescription,
                                                               boolean writeToRegistry) {
        int updated = repository.setStatusIf(doc.getId(), currentStatus, targetStatus);
        if (updated == 0) {
            return new SubmitForApprovalItemResultDto(doc.getId(), SubmitResult.CONFLICT);
        }
        var docRef = new Document();
        docRef.setId(doc.getId());
        historyRepositories.save(History.builder()
                .document(docRef)
                .userId(userId)
                .action(action)
                .description(historyDescription)
                .build());
        if (writeToRegistry) {
            registryRepository.save(Registry.builder()
                    .documentId(doc.getId())
                    .uniqueNumber(doc.getUniqueNumber())
                    .build());
        }
        return new SubmitForApprovalItemResultDto(doc.getId(), SubmitResult.SUCCESS);
    }

    private static Specification<Document> buildSearchSpec(Status status, String author,
                                                           LocalDateTime dateFrom, LocalDateTime dateTo) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (author != null && !author.isBlank()) {
                predicates.add(cb.equal(root.get("author"), author));
            }
            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), dateFrom));
            }
            if (dateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), dateTo));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
