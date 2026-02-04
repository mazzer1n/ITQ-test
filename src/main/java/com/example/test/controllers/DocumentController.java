package com.example.test.controllers;

import com.example.test.dto.document.ConcurrentApprovalRequestDto;
import com.example.test.dto.document.ConcurrentApprovalResultDto;
import com.example.test.dto.document.DocumentCreateDto;
import com.example.test.dto.document.DocumentHistoryDto;
import com.example.test.dto.document.DocumentListItemDto;
import com.example.test.dto.document.SubmitForApprovalItemResultDto;
import com.example.test.dto.document.SubmitForApprovalRequestDto;
import com.example.test.models.enums.Status;
import com.example.test.services.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;


@RestController
@RequestMapping(value = "api/document", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class DocumentController {
    private final DocumentService documentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentListItemDto create(@RequestBody @Valid DocumentCreateDto dto) {
        return documentService.create(dto);
    }

    @GetMapping
    public List<DocumentHistoryDto> get(@RequestParam List<Long> ids) {
        return documentService.get(ids);
    }

    @GetMapping("/search")
    public Page<DocumentListItemDto> search(
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo,
            Pageable pageable) {
        return documentService.search(status, author, dateFrom, dateTo, pageable);
    }

    @PostMapping("/submit")
    public List<SubmitForApprovalItemResultDto> submitForApproval(@RequestBody @Valid SubmitForApprovalRequestDto request) {
        return documentService.submitForApproval(request.ids());
    }

    @PostMapping("/approve")
    public List<SubmitForApprovalItemResultDto> approve(@RequestBody @Valid SubmitForApprovalRequestDto request) {
        return documentService.approve(request.ids());
    }

    @PostMapping("/concurrent-approval")
    public ConcurrentApprovalResultDto concurrentApproval(@RequestBody ConcurrentApprovalRequestDto request) {
        return documentService.runConcurrentApproval(request.documentId(), request.threads(), request.attempts());
    }
}
