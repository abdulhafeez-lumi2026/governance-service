package com.seera.lumi.governance.entity;

import java.time.LocalDateTime;
import com.seera.lumi.governance.model.enums.AuditStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "audit_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String userId;

  @Column(nullable = false)
  private String username;

  @Column(nullable = false)
  private String userRole;

  @Column(nullable = false)
  private String action;

  @Column(nullable = false)
  private String resource;

  @Column(columnDefinition = "TEXT")
  private String details;

  private String branchId;
  private String ipAddress;

  @Column(nullable = false)
  private LocalDateTime timestamp;

  @Enumerated(EnumType.STRING)
  private AuditStatus status;

  private String errorMessage;
  private Boolean requiresReview;

  @Column(columnDefinition = "TEXT")
  private String requestPayload;
}
