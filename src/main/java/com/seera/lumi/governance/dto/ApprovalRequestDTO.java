package com.seera.lumi.governance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApprovalRequestDTO {
  private Long id;
  private String requestType;
  private String requesterUsername;
  private String requesterRole;
  private String branchId;
  private String rentalId;
  private BigDecimal requestedValue;
  private String reason;
  private String status;
  private LocalDateTime createdAt;
  private String approverComments;
  private Map<String, Object> requestDetails;
}
