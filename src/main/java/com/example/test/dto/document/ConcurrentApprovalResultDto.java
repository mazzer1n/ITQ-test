package com.example.test.dto.document;

import com.example.test.models.enums.Status;
import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class ConcurrentApprovalResultDto {
    private int successCount;
    private int conflictOrErrorCount;
    private Status finalDocumentStatus;
}
