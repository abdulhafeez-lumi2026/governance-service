package com.seera.lumi.governance.model;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalWorkflowState {
  private String status;
  private String currentApproverLevel;
  private int escalationLevel;
  private LocalDateTime lastNotificationSent;
  private List<String> notifiedApprovers;
  private int reminderCount;
}
