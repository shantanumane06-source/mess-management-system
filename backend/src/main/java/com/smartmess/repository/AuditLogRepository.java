package com.smartmess.repository;

import com.smartmess.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, Long entityId);
    List<AuditLog> findTop100ByEntityTypeOrderByCreatedAtDesc(String entityType);
    List<AuditLog> findTop100ByOrderByCreatedAtDesc();
}
