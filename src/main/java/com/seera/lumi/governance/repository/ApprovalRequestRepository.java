package com.seera.lumi.governance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.seera.lumi.governance.entity.ApprovalRequest;
import com.seera.lumi.governance.model.enums.ApprovalStatus;

@Repository
public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, Long> {

  List<ApprovalRequest> findByStatusAndBranchId(ApprovalStatus status, String branchId);

  List<ApprovalRequest> findByRequesterUserIdAndStatus(String userId, ApprovalStatus status);

  Optional<ApprovalRequest> findByWorkflowId(String workflowId);

  @Query("SELECT ar FROM ApprovalRequest ar WHERE ar.branchId = :branchId "
      + "AND ar.status = 'PENDING' AND ar.requiredApproverRole IN :roles "
      + "ORDER BY ar.createdAt DESC")
  List<ApprovalRequest> findPendingRequestsForRoles(String branchId, List<String> roles);
}
