package com.seera.lumi.governance.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeCSVRecord {
    private String successFactorsId;
    private String email;
    private String fullName;
    private String firstName;
    private String lastName;
    private String department;
    private String title;
}