package com.seera.lumi.governance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "admin_action_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminActionConfig {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(unique = true, nullable = false)
  private String actionCode;

  @Column(nullable = false)
  private String actionName;

  @Column(nullable = false)
  private String ruleName;

  private Boolean requiresApproval = true;
  private Boolean highRisk = false;
  private Integer approvalTimeoutHours = 24;
  private Boolean escalationEnabled = true;
  private String description;
  private Boolean isActive = true;
}
