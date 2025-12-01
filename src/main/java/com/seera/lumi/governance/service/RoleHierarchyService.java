package com.seera.lumi.governance.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import com.seera.lumi.governance.repository.RoleHierarchyRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoleHierarchyService {

  private final RoleHierarchyRepository roleHierarchyRepo;

  public List<String> getApproverRoles(String requesterRole) {
    return roleHierarchyRepo.findApproverRolesFor(requesterRole);
  }

  public String getRequiredApproverRole(String requesterRole, String action, BigDecimal value) {
    List<String> approvers = getApproverRoles(requesterRole);

    if (approvers.isEmpty()) {
      throw new IllegalStateException("No approver found for role: " + requesterRole);
    }

    if ("GIVE_WAIVER".equals(action) && value != null) {
      if (value.compareTo(new BigDecimal("80")) > 0) {
        return "BRANCH_REGIONAL_MANAGER";
      } else if (value.compareTo(new BigDecimal("50")) > 0) {
        return approvers.stream()
            .filter(r -> r.equals("BRANCH_SUPERVISOR") || r.equals("BRANCH_REGIONAL_MANAGER"))
            .findFirst().orElse(approvers.get(0));
      } else {
        return approvers.stream().filter(r -> !r.equals("BRANCH_STAFF")).findFirst()
            .orElse(approvers.get(0));
      }
    }

    return approvers.get(approvers.size() - 1);
  }

  public boolean canUserApprove(String approverRole, String requesterRole) {
    return roleHierarchyRepo.canApprove(approverRole, requesterRole).isPresent();
  }

  public String getNextHigherRole(String currentRole) {
    Map<String, String> hierarchy = Map.of("BRANCH_MANAGER", "BRANCH_SUPERVISOR",
        "BRANCH_SUPERVISOR", "BRANCH_REGIONAL_MANAGER");
    return hierarchy.get(currentRole);
  }
}
