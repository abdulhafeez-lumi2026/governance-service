package com.seera.lumi.governance.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
  private String id;
  private String username;
  private String email;
  private String role;
  private String branchId;
  private String phoneNumber;
}
