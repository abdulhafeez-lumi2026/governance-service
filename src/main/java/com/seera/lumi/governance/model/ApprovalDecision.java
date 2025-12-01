package com.seera.lumi.governance.model;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalDecision {
  private String approverId;
  private String approverRole;
  private String comments;
  private LocalDateTime decidedAt;
}
