package com.example.test.repositories;

import com.example.test.models.History;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistoryRepositories extends JpaRepository<History, Long> {
}
