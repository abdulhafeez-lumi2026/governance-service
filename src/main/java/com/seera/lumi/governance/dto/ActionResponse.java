package com.seera.lumi.governance.dto;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActionResponse {
  private boolean authorized;
  private boolean requiresApproval;
  private String message;
  private Long approvalRequestId;
  private String workflowId;
  private Map<String, Object> validationErrors;
}
