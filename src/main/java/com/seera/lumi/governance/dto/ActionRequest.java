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
public class ActionRequest {
  private String action;
  private String resourceId;
  private Map<String, Object> params;
  private String reason;
}
