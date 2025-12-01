package com.seera.lumi.governance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.seera.lumi.governance.entity.RoleHierarchy;

@Repository
public interface RoleHierarchyRepository extends JpaRepository<RoleHierarchy, Long> {

  @Query("SELECT rh.role FROM RoleHierarchy rh WHERE rh.canApproveForRole = :role "
      + "ORDER BY rh.hierarchyLevel DESC")
  List<String> findApproverRolesFor(String role);

  @Query("SELECT rh FROM RoleHierarchy rh WHERE rh.role = :approverRole "
      + "AND rh.canApproveForRole = :requesterRole")
  Optional<RoleHierarchy> canApprove(String approverRole, String requesterRole);
}
