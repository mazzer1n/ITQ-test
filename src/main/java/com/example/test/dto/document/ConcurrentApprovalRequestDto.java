package com.example.test.dto.document;

public record ConcurrentApprovalRequestDto(
        Long documentId,
        int threads,
        int attempts
) {
}
