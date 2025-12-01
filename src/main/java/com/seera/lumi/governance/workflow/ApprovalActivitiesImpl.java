package com.seera.lumi.governance.workflow;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import com.seera.lumi.governance.dto.User;
import com.seera.lumi.governance.entity.ApprovalNotification;
import com.seera.lumi.governance.entity.ApprovalRequest;
import com.seera.lumi.governance.model.ApprovalDecision;
import com.seera.lumi.governance.model.ApprovalWorkflowInput;
import com.seera.lumi.governance.model.enums.ApprovalStatus;
import com.seera.lumi.governance.repository.AdminActionConfigRepository;
import com.seera.lumi.governance.repository.ApprovalNotificationRepository;
import com.seera.lumi.governance.repository.ApprovalRequestRepository;
import com.seera.lumi.governance.service.AuditService;
import com.seera.lumi.governance.service.NotificationService;
import com.seera.lumi.governance.service.RoleHierarchyService;
import com.seera.lumi.governance.service.external.AdminServiceClient;
import com.seera.lumi.governance.service.external.UserServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class ApprovalActivitiesImpl implements ApprovalActivities {

  private final RoleHierarchyService roleHierarchyService;
  private final UserServiceClient userServiceClient;
  private final AdminServiceClient adminServiceClient;
  private final NotificationService notificationService;
  private final AuditService auditService;
  private final ApprovalRequestRepository approvalRequestRepo;
  private final AdminActionConfigRepository actionConfigRepo;
  private final ApprovalNotificationRepository notificationRepo;

  @Override
  public String determineRequiredApproverRole(String requesterRole, String requestType,
      BigDecimal value) {
    return roleHierarchyService.getRequiredApproverRole(requesterRole, requestType, value);
  }

  @Override
  public List<String> getEligibleApprovers(String branchId, String requiredRole,
      String requesterRole) {
    log.info("Getting eligible approvers for branch: {}, role: {}", branchId, requiredRole);

    List<String> approverRoles = roleHierarchyService.getApproverRoles(requesterRole);

    approverRoles = approverRoles.stream().filter(role -> isRoleSufficient(role, requiredRole))
        .collect(Collectors.toList());

    List<User> users = userServiceClient.getUsersByBranchAndRoles(branchId, approverRoles);

    List<String> approverIds = users.stream().map(User::getId).collect(Collectors.toList());

    log.info("Found {} eligible approvers", approverIds.size());
    return approverIds;
  }

  @Override
  public String getNextHigherRole(String currentRole) {
    return roleHierarchyService.getNextHigherRole(currentRole);
  }

  @Override
  public void sendApprovalNotifications(List<String> approverIds, ApprovalWorkflowInput input,
      String role) {
    log.info("Sending approval notifications to {} approvers", approverIds.size());

    for (String approverId : approverIds) {
      User approver = userServiceClient.getUserById(approverId);
      notificationService.sendApprovalNotification(approver, input, role, false);

      // Create notification record
      ApprovalNotification notification = new ApprovalNotification();
      notification.setApprovalRequestId(input.getApprovalRequestId());
      notification.setNotifiedUserId(approverId);
      notification.setNotifiedRole(role);
      notification.setNotificationSentAt(java.time.LocalDateTime.now());
      notificationRepo.save(notification);
    }
  }

  @Override
  public void sendReminderNotification(List<String> approverIds, ApprovalWorkflowInput input,
      String role) {
    log.info("Sending reminder to {} approvers", approverIds.size());

    for (String approverId : approverIds) {
      User approver = userServiceClient.getUserById(approverId);
      notificationService.sendReminderNotification(approver, input, role);
    }
  }

  @Override
  public void sendEscalationNotification(List<String> approverIds, ApprovalWorkflowInput input,
      String newRole, String previousRole) {
    log.info("Escalating to {} - {} approvers", newRole, approverIds.size());

    for (String approverId : approverIds) {
      User approver = userServiceClient.getUserById(approverId);
      notificationService.sendEscalationNotification(approver, input, newRole, previousRole);

      // Create notification record
      ApprovalNotification notification = new ApprovalNotification();
      notification.setApprovalRequestId(input.getApprovalRequestId());
      notification.setNotifiedUserId(approverId);
      notification.setNotifiedRole(newRole);
      notification.setNotificationSentAt(java.time.LocalDateTime.now());
      notificationRepo.save(notification);
    }
  }

  @Override
  public void notifyRequester(String requesterId, boolean approved, ApprovalDecision decision) {
    User requester = userServiceClient.getUserById(requesterId);
    notificationService.sendDecisionNotification(requester, approved, decision);
  }

  @Override
  public void executeApprovedAction(ApprovalWorkflowInput input, ApprovalDecision decision) {
    log.info("Executing approved action: {} for rental: {}", input.getRequestType(),
        input.getRentalId());

    Map<String, Object> auditContext = new HashMap<>();
    auditContext.put("approvedBy", decision.getApproverId());
    auditContext.put("approverRole", decision.getApproverRole());
    auditContext.put("comments", decision.getComments());

    if ("GIVE_WAIVER".equals(input.getRequestType())) {
      adminServiceClient.giveWaiver(input.getRentalId(), input.getRequestedValue(),
          input.getReason() + " [Approved by: " + decision.getApproverId() + "]");

    } else if ("UPGRADE_CAR".equals(input.getRequestType())) {
      String fromGroup = (String) input.getRequestDetails().get("fromGroup");
      String toGroup = (String) input.getRequestDetails().get("toGroup");
      adminServiceClient.upgradeCarWithoutCharge(input.getRentalId(), fromGroup, toGroup);
    }

    // Audit
    var config = actionConfigRepo.findByActionCode(input.getRequestType()).orElse(null);
    boolean highRisk = config != null && config.getHighRisk();
    auditService.logSuccess(input.getRequestType(), input.getRentalId(), auditContext, highRisk);

    // Update database
    ApprovalRequest request =
        approvalRequestRepo.findById(input.getApprovalRequestId()).orElse(null);
    if (request != null) {
      request.setStatus(ApprovalStatus.APPROVED);
      request.setApprovedBy(decision.getApproverId());
      request.setApprovedAt(decision.getDecidedAt());
      request.setApproverComments(decision.getComments());
      approvalRequestRepo.save(request);
    }
  }

  @Override
  public void logWorkflowError(Long requestId, String error) {
    log.error("Workflow error for request {}: {}", requestId, error);

    ApprovalRequest request = approvalRequestRepo.findById(requestId).orElse(null);
    if (request != null) {
      request.setStatus(ApprovalStatus.FAILED);
      approvalRequestRepo.save(request);
    }

    Map<String, Object> context = Map.of("error", error, "requestId", requestId);
    auditService.logFailure("APPROVAL_WORKFLOW", "workflow", context, error);
  }

  private boolean isRoleSufficient(String userRole, String requiredRole) {
    Map<String, Integer> levels = Map.of("BRANCH_STAFF", 1, "BRANCH_MANAGER", 2,
        "BRANCH_SUPERVISOR", 3, "BRANCH_REGIONAL_MANAGER", 4);
    return levels.getOrDefault(userRole, 0) >= levels.getOrDefault(requiredRole, 0);
  }
}
