package com.seera.lumi.governance.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeDTO {
  private Long id;
  private String successFactorsId;
  private String email;
  private String fullName;
  private String firstName;
  private String lastName;
  private String department;
  private String title;
  private Long managerId;
  private String managerName;
  private Integer level;
  @Builder.Default
  private List<EmployeeDTO> directReports = new ArrayList<>();
}
