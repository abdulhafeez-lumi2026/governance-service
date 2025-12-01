package com.seera.lumi.governance.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.seera.lumi.governance.entity.ApprovalNotification;

@Repository
public interface ApprovalNotificationRepository extends JpaRepository<ApprovalNotification, Long> {

  List<ApprovalNotification> findByNotifiedUserIdAndReadAtIsNull(String userId);

  @Query("SELECT COUNT(n) FROM ApprovalNotification n WHERE n.notifiedUserId = :userId "
      + "AND n.readAt IS NULL")
  long countUnreadNotifications(String userId);

  List<ApprovalNotification> findByApprovalRequestId(Long requestId);
}
