package com.seera.lumi.governance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.seera.lumi.governance.entity.AdminActionConfig;

@Repository
public interface AdminActionConfigRepository extends JpaRepository<AdminActionConfig, Long> {
  Optional<AdminActionConfig> findByActionCode(String actionCode);

  List<AdminActionConfig> findByIsActiveTrue();
}
