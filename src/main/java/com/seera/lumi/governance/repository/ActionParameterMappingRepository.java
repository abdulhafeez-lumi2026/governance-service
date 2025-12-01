package com.seera.lumi.governance.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.seera.lumi.governance.entity.ActionParameterMapping;

@Repository
public interface ActionParameterMappingRepository
    extends JpaRepository<ActionParameterMapping, Long> {
  List<ActionParameterMapping> findByActionCode(String actionCode);
}
