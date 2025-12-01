package com.seera.lumi.governance.workflow;

import com.seera.lumi.governance.model.ApprovalDecision;
import com.seera.lumi.governance.model.ApprovalResult;
import com.seera.lumi.governance.model.ApprovalWorkflowInput;
import com.seera.lumi.governance.model.ApprovalWorkflowState;
import io.temporal.workflow.QueryMethod;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface ApprovalWorkflow {

  @WorkflowMethod
  ApprovalResult processApprovalRequest(ApprovalWorkflowInput input);

  @SignalMethod
  void approve(ApprovalDecision decision);

  @SignalMethod
  void reject(ApprovalDecision decision);

  @QueryMethod
  String getStatus();

  @QueryMethod
  ApprovalWorkflowState getWorkflowState();
}
