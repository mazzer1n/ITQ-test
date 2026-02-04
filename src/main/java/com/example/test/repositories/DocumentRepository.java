package com.example.test.repositories;

import com.example.test.dto.history.HistoryDto;
import com.example.test.models.Document;
import com.example.test.models.enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long>, JpaSpecificationExecutor<Document> {

    List<Document> findAllByIdIn(Collection<Long> ids);

    Page<Document> findByStatus(Status status, Pageable pageable);

    @Modifying
    @Query("UPDATE Document d SET d.status = :newStatus WHERE d.id = :id AND d.status = :currentStatus")
    int setStatusIf(@Param("id") Long id, @Param("currentStatus") Status currentStatus, @Param("newStatus") Status newStatus);

    @Query("""
    select d.id as documentId,
           h.action as action,
           h.createdAt as createdAt,
           h.description as description,
           h.userId as userId
        from Document d
        join History h on h.document.id = d.id
        where d.id in :ids
    """)
    List<HistoryDto> getHistoriesByDocumentIds(List<Long> ids);
}
