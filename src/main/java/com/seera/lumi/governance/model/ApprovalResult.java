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
public class ApprovalResult {
  private boolean approved;
  private String approvedBy;
  private LocalDateTime approvedAt;
  private String comments;
  private String finalStatus;
  private String message;
}
