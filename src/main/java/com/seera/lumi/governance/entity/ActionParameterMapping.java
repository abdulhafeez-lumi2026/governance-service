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
@Table(name = "action_parameter_mapping")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActionParameterMapping {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String actionCode;

  @Column(nullable = false)
  private String paramKey;

  @Column(nullable = false)
  private String ruleFieldName;

  private String dataType;
  private Boolean isRequired = false;
}
