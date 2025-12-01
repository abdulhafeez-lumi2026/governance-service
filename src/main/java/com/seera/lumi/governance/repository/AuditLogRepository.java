package com.seera.lumi.governance.repository;

import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.seera.lumi.governance.entity.AuditLog;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

  @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.userId = :userId "
      + "AND a.action = :action AND a.timestamp >= :since AND a.status = 'SUCCESS'")
  long countUserActionsSince(String userId, String action, LocalDateTime since);
}
