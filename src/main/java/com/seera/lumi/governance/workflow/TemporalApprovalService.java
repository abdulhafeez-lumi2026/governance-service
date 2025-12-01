package com.seera.lumi.governance.workflow;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.seera.lumi.governance.model.ApprovalDecision;
import com.seera.lumi.governance.model.ApprovalWorkflowInput;
import com.seera.lumi.governance.model.ApprovalWorkflowState;
import com.seera.lumi.governance.repository.ApprovalRequestRepository;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class TemporalApprovalService {

  private  WorkflowClient workflowClient;
  private final ApprovalRequestRepository approvalRequestRepo;

  @Value("${temporal.task-queue}")
  private String taskQueue;

  public String startApprovalWorkflow(ApprovalWorkflowInput input) {
    String workflowId = "approval-" + input.getApprovalRequestId();

    log.info("Starting approval workflow: {}", workflowId);

    WorkflowOptions options = WorkflowOptions.newBuilder().setWorkflowId(workflowId)
        .setTaskQueue(taskQueue).setWorkflowExecutionTimeout(Duration.ofHours(48)).build();

    ApprovalWorkflow workflow = workflowClient.newWorkflowStub(ApprovalWorkflow.class, options);

    WorkflowClient.start(workflow::processApprovalRequest, input);

    return workflowId;
  }

  public void approveRequest(Long requestId, ApprovalDecision decision) {
    String workflowId = "approval-" + requestId;
    log.info("Sending approve signal to workflow: {}", workflowId);

    ApprovalWorkflow workflow = workflowClient.newWorkflowStub(ApprovalWorkflow.class, workflowId);

    workflow.approve(decision);
  }

  public void rejectRequest(Long requestId, ApprovalDecision decision) {
    String workflowId = "approval-" + requestId;
    log.info("Sending reject signal to workflow: {}", workflowId);

    ApprovalWorkflow workflow = workflowClient.newWorkflowStub(ApprovalWorkflow.class, workflowId);

    workflow.reject(decision);
  }

  public String getWorkflowStatus(Long requestId) {
    String workflowId = "approval-" + requestId;

    try {
      ApprovalWorkflow workflow =
          workflowClient.newWorkflowStub(ApprovalWorkflow.class, workflowId);
      return workflow.getStatus();
    } catch (Exception e) {
      log.error("Error getting workflow status", e);
      return "UNKNOWN";
    }
  }

  public ApprovalWorkflowState getWorkflowState(Long requestId) {
    String workflowId = "approval-" + requestId;

    ApprovalWorkflow workflow = workflowClient.newWorkflowStub(ApprovalWorkflow.class, workflowId);

    return workflow.getWorkflowState();
  }
}
