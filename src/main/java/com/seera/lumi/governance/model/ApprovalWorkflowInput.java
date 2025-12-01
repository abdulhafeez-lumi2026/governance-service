package com.seera.lumi.governance.model;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalWorkflowInput {
  private Long approvalRequestId;
  private String requestType;
  private String requesterUserId;
  private String requesterUsername;
  private String requesterRole;
  private String branchId;
  private String rentalId;
  private BigDecimal requestedValue;
  private String reason;
  private Map<String, Object> requestDetails;
}
