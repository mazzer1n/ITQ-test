package com.example.test.dto.document;

import com.example.test.models.enums.Status;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
@Getter
public class DocumentListItemDto {
    private Long id;
    private UUID uniqueNumber;
    private String author;
    private String name;
    private Status status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static DocumentListItemDto from(com.example.test.models.Document d) {
        return DocumentListItemDto.builder()
                .id(d.getId())
                .uniqueNumber(d.getUniqueNumber())
                .author(d.getAuthor())
                .name(d.getName())
                .status(d.getStatus())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }
}
