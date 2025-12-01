package com.seera.lumi.governance.service;

import java.util.Map;
import org.springframework.stereotype.Service;
import com.seera.lumi.governance.dto.User;
import com.seera.lumi.governance.model.ApprovalDecision;
import com.seera.lumi.governance.model.ApprovalWorkflowInput;
import com.seera.lumi.governance.service.external.NotificationServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

  private final NotificationServiceClient notificationClient;

  public void sendApprovalNotification(User approver, ApprovalWorkflowInput input, String role,
      boolean isEscalation) {
    log.info("Sending approval notification to: {} ({})", approver.getUsername(), role);

    Map<String, Object> notification = Map.of("to", approver.getEmail(), "subject",
        "Approval Request: " + input.getRequestType(), "template", "approval-request", "data",
        Map.of("approverName", approver.getUsername(), "requesterName",
            input.getRequesterUsername(), "actionType", input.getRequestType(), "resourceId",
            input.getRentalId(), "requestedValue", input.getRequestedValue(), "reason",
            input.getReason(), "isEscalation", isEscalation, "approvalRequestId",
            input.getApprovalRequestId()));

    try {
      notificationClient.sendNotification(notification);
    } catch (Exception e) {
      log.error("Failed to send notification", e);
    }
  }

  public void sendReminderNotification(User approver, ApprovalWorkflowInput input, String role) {
    log.info("Sending reminder notification to: {}", approver.getUsername());

    Map<String, Object> notification = Map.of("to", approver.getEmail(), "subject",
        "REMINDER: Pending Approval Request", "template", "approval-reminder", "data",
        Map.of("approverName", approver.getUsername(), "requesterName",
            input.getRequesterUsername(), "actionType", input.getRequestType(), "approvalRequestId",
            input.getApprovalRequestId()));

    try {
      notificationClient.sendNotification(notification);
    } catch (Exception e) {
      log.error("Failed to send reminder", e);
    }
  }

  public void sendEscalationNotification(User approver, ApprovalWorkflowInput input, String newRole,
      String previousRole) {
    log.info("Sending escalation notification to: {} ({})", approver.getUsername(), newRole);

    Map<String, Object> notification = Map.of("to", approver.getEmail(), "subject",
        "ESCALATED: Approval Request", "template", "approval-escalation", "data",
        Map.of("approverName", approver.getUsername(), "requesterName",
            input.getRequesterUsername(), "actionType", input.getRequestType(), "previousRole",
            previousRole, "newRole", newRole, "approvalRequestId", input.getApprovalRequestId()));

    try {
      notificationClient.sendNotification(notification);
    } catch (Exception e) {
      log.error("Failed to send escalation notification", e);
    }
  }

  public void sendDecisionNotification(User requester, boolean approved,
      ApprovalDecision decision) {
    log.info("Sending decision notification to: {} - {}", requester.getUsername(),
        approved ? "APPROVED" : "REJECTED");

    Map<String, Object> notification = Map.of("to", requester.getEmail(), "subject",
        approved ? "Request Approved" : "Request Rejected", "template", "approval-decision", "data",
        Map.of("requesterName", requester.getUsername(), "approved", approved, "approverComments",
            decision != null ? decision.getComments() : ""));

    try {
      notificationClient.sendNotification(notification);
    } catch (Exception e) {
      log.error("Failed to send decision notification", e);
    }
  }
}
