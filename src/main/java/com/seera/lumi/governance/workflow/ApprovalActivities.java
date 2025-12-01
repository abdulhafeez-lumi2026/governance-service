package com.seera.lumi.governance.workflow;

import java.math.BigDecimal;
import java.util.List;
import com.seera.lumi.governance.model.ApprovalDecision;
import com.seera.lumi.governance.model.ApprovalWorkflowInput;
import io.temporal.activity.ActivityInterface;

@ActivityInterface
public interface ApprovalActivities {

  String determineRequiredApproverRole(String requesterRole, String requestType, BigDecimal value);

  List<String> getEligibleApprovers(String branchId, String requiredRole, String requesterRole);

  String getNextHigherRole(String currentRole);

  void sendApprovalNotifications(List<String> approverIds, ApprovalWorkflowInput input,
      String role);

  void sendReminderNotification(List<String> approverIds, ApprovalWorkflowInput input, String role);

  void sendEscalationNotification(List<String> approverIds, ApprovalWorkflowInput input,
      String newRole, String previousRole);

  void notifyRequester(String requesterId, boolean approved, ApprovalDecision decision);

  void executeApprovedAction(ApprovalWorkflowInput input, ApprovalDecision decision);

  void logWorkflowError(Long requestId, String error);
}
