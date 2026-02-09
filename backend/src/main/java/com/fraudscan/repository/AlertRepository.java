package com.fraudscan.repository;

import com.fraudscan.model.AlertEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

// TODO: replace with implementation from Task 2 once available
public interface AlertRepository extends JpaRepository<AlertEvent, UUID> {

    Page<AlertEvent> findBySeverityOrderByCreatedAtDesc(AlertEvent.Severity severity, Pageable pageable);

    Page<AlertEvent> findByStatusOrderByCreatedAtDesc(AlertEvent.AlertStatus status, Pageable pageable);
}
