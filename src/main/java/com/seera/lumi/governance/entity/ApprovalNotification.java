package com.seera.lumi.governance.entity;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "approval_notification")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalNotification {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long approvalRequestId;

  @Column(nullable = false)
  private String notifiedUserId;

  @Column(nullable = false)
  private String notifiedRole;

  @Column(nullable = false)
  private LocalDateTime notificationSentAt;

  private LocalDateTime readAt;
}
