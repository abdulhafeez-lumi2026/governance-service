package com.seera.lumi.governance.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeHierarchyDTO {
  private EmployeeDTO employee;
  private List<EmployeeDTO> managers; // From direct manager to CEO
  private List<EmployeeDTO> directReports;
  private List<EmployeeDTO> allSubordinates; // All employees below this person
  private Integer totalSubordinateCount;
}
