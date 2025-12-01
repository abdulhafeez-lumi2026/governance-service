package com.seera.lumi.governance.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.seera.lumi.governance.model.enums.ApprovalStatus;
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
@Table(name = "approval_request")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalRequest {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String requestType;

  @Column(nullable = false)
  private String requesterUserId;

  @Column(nullable = false)
  private String requesterUsername;

  @Column(nullable = false)
  private String requesterRole;

  @Column(nullable = false)
  private String branchId;

  private String rentalId;
  private BigDecimal requestedValue;

  @Column(columnDefinition = "TEXT")
  private String reason;

  @Column(columnDefinition = "JSON")
  private String requestDetails;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ApprovalStatus status;

  @Column(nullable = false)
  private String requiredApproverRole;

  private String workflowId;

  @Column(nullable = false)
  private LocalDateTime createdAt;

  private LocalDateTime expiresAt;
  private String approvedBy;
  private LocalDateTime approvedAt;

  @Column(columnDefinition = "TEXT")
  private String approverComments;
}
