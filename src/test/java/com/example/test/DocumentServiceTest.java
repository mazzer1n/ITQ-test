package com.example.test;

import com.example.test.config.context.UserContext;
import com.example.test.dto.document.*;
import com.example.test.models.Document;
import com.example.test.models.Registry;
import com.example.test.models.enums.Status;
import com.example.test.repositories.DocumentRepository;
import com.example.test.repositories.RegistryRepository;
import com.example.test.services.DocumentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class DocumentServiceTest {

    @Autowired
    DocumentService documentService;
    @Autowired
    DocumentRepository documentRepository;
    @Autowired
    UserContext userContext;
    @MockitoBean
    RegistryRepository registryRepository;

    @BeforeEach
    void setUp() {
        userContext.setUserId(1L);
    }

    @AfterEach
    void tearDown() {
        userContext.clear();
    }

    @Test
    void happyPath_singleDocument_createThenSubmitThenApprove() {
        DocumentListItemDto created = documentService.create(new DocumentCreateDto("Док 1", "author1"));
        assertThat(created).isNotNull();
        assertThat(created.getStatus()).isEqualTo(Status.DRAFT);
        Long id = created.getId();

        List<SubmitForApprovalItemResultDto> submitResults = documentService.submitForApproval(List.of(id));
        assertThat(submitResults).hasSize(1);
        assertThat(submitResults.get(0).result()).isEqualTo(SubmitResult.SUCCESS);

        List<SubmitForApprovalItemResultDto> approveResults = documentService.approve(List.of(id));
        assertThat(approveResults).hasSize(1);
        assertThat(approveResults.get(0).result()).isEqualTo(SubmitResult.SUCCESS);

        Document doc = documentRepository.findById(id).orElseThrow();
        assertThat(doc.getStatus()).isEqualTo(Status.APPROVED);
    }

    @Test
    void batchSubmit_multipleDocuments_allSuccess() {
        DocumentListItemDto d1 = documentService.create(new DocumentCreateDto("Док 1", "a1"));
        DocumentListItemDto d2 = documentService.create(new DocumentCreateDto("Док 2", "a2"));
        DocumentListItemDto d3 = documentService.create(new DocumentCreateDto("Док 3", "a3"));
        List<Long> ids = List.of(d1.getId(), d2.getId(), d3.getId());

        List<SubmitForApprovalItemResultDto> results = documentService.submitForApproval(ids);
        assertThat(results).hasSize(3);
        assertThat(results).allMatch(r -> r.result() == SubmitResult.SUCCESS);
    }

    @Test
    void batchApprove_partialResults_someSuccessSomeNotFound() {
        DocumentListItemDto d1 = documentService.create(new DocumentCreateDto("Док 1", "a1"));
        DocumentListItemDto d2 = documentService.create(new DocumentCreateDto("Док 2", "a2"));
        documentService.submitForApproval(List.of(d1.getId(), d2.getId()));
        List<Long> ids = List.of(d1.getId(), d2.getId(), 99999L); // 99999 не существует

        List<SubmitForApprovalItemResultDto> results = documentService.approve(ids);
        assertThat(results).hasSize(3);
        assertThat(results.stream().filter(r -> r.result() == SubmitResult.SUCCESS).count()).isEqualTo(2);
        assertThat(results.stream().filter(r -> r.result() == SubmitResult.NOT_FOUND).count()).isEqualTo(1);
    }

    @Test
    void approve_registrySaveFails_rollbackAndReturnRegistryError() {
        DocumentListItemDto created = documentService.create(new DocumentCreateDto("Док 1", "a1"));
        documentService.submitForApproval(List.of(created.getId()));
        when(registryRepository.save(any(Registry.class))).thenThrow(new RuntimeException("DB error"));

        List<SubmitForApprovalItemResultDto> results = documentService.approve(List.of(created.getId()));
        assertThat(results).hasSize(1);
        assertThat(results.get(0).result()).isEqualTo(SubmitResult.REGISTRY_ERROR);

        Document doc = documentRepository.findById(created.getId()).orElseThrow();
        assertThat(doc.getStatus()).isEqualTo(Status.SUBMITTED);
    }
}
