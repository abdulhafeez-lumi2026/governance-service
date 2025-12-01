package com.seera.lumi.governance.workflow;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import com.seera.lumi.governance.model.ApprovalDecision;
import com.seera.lumi.governance.model.ApprovalResult;
import com.seera.lumi.governance.model.ApprovalWorkflowInput;
import com.seera.lumi.governance.model.ApprovalWorkflowState;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ApprovalWorkflowImpl implements ApprovalWorkflow {

  private String currentStatus = "PENDING";
  private ApprovalDecision decision;
  private ApprovalWorkflowState state = ApprovalWorkflowState.builder().status("PENDING")
      .escalationLevel(0).notifiedApprovers(new ArrayList<>()).reminderCount(0).build();

  private final ActivityOptions activityOptions =
      ActivityOptions.newBuilder().setStartToCloseTimeout(Duration.ofMinutes(5))
          .setRetryOptions(RetryOptions.newBuilder().setMaximumAttempts(3)
              .setInitialInterval(Duration.ofSeconds(10)).setBackoffCoefficient(2.0).build())
          .build();

  private final ApprovalActivities activities =
      Workflow.newActivityStub(ApprovalActivities.class, activityOptions);

  @Override
  public ApprovalResult processApprovalRequest(ApprovalWorkflowInput input) {

    Workflow.getLogger(ApprovalWorkflowImpl.class)
        .info("Starting approval workflow for request: {}", input.getApprovalRequestId());

    try {
      // Determine required approver role
      String requiredRole = activities.determineRequiredApproverRole(input.getRequesterRole(),
          input.getRequestType(), input.getRequestedValue());

      state.setCurrentApproverLevel(requiredRole);

      // Get eligible approvers
      List<String> approvers = activities.getEligibleApprovers(input.getBranchId(), requiredRole,
          input.getRequesterRole());

      if (approvers.isEmpty()) {
        throw new IllegalStateException("No eligible approvers found");
      }

      state.setNotifiedApprovers(approvers);

      // Send initial notifications
      activities.sendApprovalNotifications(approvers, input, requiredRole);
      state.setLastNotificationSent(LocalDateTime.now());

      // Wait for approval with timeout and escalation
      boolean approved = waitForApprovalWithEscalation(input, approvers, requiredRole);

      if (approved && decision != null) {
        // Execute the approved action
        activities.executeApprovedAction(input, decision);

        // Notify requester
        activities.notifyRequester(input.getRequesterUserId(), true, decision);

        currentStatus = "APPROVED";
        state.setStatus("APPROVED");

        return ApprovalResult.builder().approved(true).approvedBy(decision.getApproverId())
            .approvedAt(decision.getDecidedAt()).comments(decision.getComments())
            .finalStatus("APPROVED").message("Request approved and executed").build();

      } else {
        // Rejected or expired
        activities.notifyRequester(input.getRequesterUserId(), false, decision);

        currentStatus = decision != null ? "REJECTED" : "EXPIRED";
        state.setStatus(currentStatus);

        return ApprovalResult.builder().approved(false)
            .approvedBy(decision != null ? decision.getApproverId() : null)
            .approvedAt(decision != null ? decision.getDecidedAt() : null)
            .comments(decision != null ? decision.getComments() : "Request expired")
            .finalStatus(currentStatus)
            .message(decision != null ? "Request rejected" : "Request expired - no response")
            .build();
      }

    } catch (Exception e) {
      currentStatus = "FAILED";
      state.setStatus("FAILED");

      activities.logWorkflowError(input.getApprovalRequestId(), e.getMessage());

      return ApprovalResult.builder().approved(false).finalStatus("FAILED")
          .message("Workflow failed: " + e.getMessage()).build();
    }
  }

  private boolean waitForApprovalWithEscalation(ApprovalWorkflowInput input,
      List<String> currentApprovers, String currentRole) {

    Duration initialTimeout = Duration.ofHours(4);
    Duration escalationTimeout = Duration.ofHours(2);
    int maxEscalations = 3;

    for (int escalation = 0; escalation <= maxEscalations; escalation++) {
      state.setEscalationLevel(escalation);

      Duration timeout = escalation == 0 ? initialTimeout : escalationTimeout;

      // Wait for signal with timeout
      boolean receivedDecision = Workflow.await(timeout, () -> decision != null);

      if (receivedDecision) {
        return !decision.getComments().contains("REJECT");
      }

      // No response - send reminder or escalate
      if (escalation < maxEscalations) {

        if (escalation == 0) {
          // First timeout: Send reminder
          activities.sendReminderNotification(currentApprovers, input, currentRole);
          state.setReminderCount(state.getReminderCount() + 1);

        } else {
          // Subsequent timeouts: Escalate
          String higherRole = activities.getNextHigherRole(currentRole);

          if (higherRole != null) {
            List<String> higherApprovers = activities.getEligibleApprovers(input.getBranchId(),
                higherRole, input.getRequesterRole());

            if (!higherApprovers.isEmpty()) {
              activities.sendEscalationNotification(higherApprovers, input, higherRole,
                  currentRole);

              currentApprovers = higherApprovers;
              currentRole = higherRole;
              state.setCurrentApproverLevel(higherRole);
              state.setNotifiedApprovers(higherApprovers);
            }
          }
        }

        state.setLastNotificationSent(LocalDateTime.now());
      }
    }

    return false;
  }

  @Override
  public void approve(ApprovalDecision approvalDecision) {
    if (this.decision == null && "PENDING".equals(currentStatus)) {
      this.decision = approvalDecision;
      this.currentStatus = "APPROVED";
      state.setStatus("APPROVED");
    }
  }

  @Override
  public void reject(ApprovalDecision rejectionDecision) {
    if (this.decision == null && "PENDING".equals(currentStatus)) {
      this.decision = rejectionDecision;
      this.decision.setComments("REJECT: " + rejectionDecision.getComments());
      this.currentStatus = "REJECTED";
      state.setStatus("REJECTED");
    }
  }

  @Override
  public String getStatus() {
    return currentStatus;
  }

  @Override
  public ApprovalWorkflowState getWorkflowState() {
    return state;
  }
}
