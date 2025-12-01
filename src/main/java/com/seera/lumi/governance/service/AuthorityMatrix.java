package com.seera.lumi.governance.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seera.lumi.governance.dto.ActionRequest;
import com.seera.lumi.governance.dto.ActionResponse;
import com.seera.lumi.governance.entity.ActionParameterMapping;
import com.seera.lumi.governance.entity.AdminActionConfig;
import com.seera.lumi.governance.entity.ApprovalRequest;
import com.seera.lumi.governance.model.ApprovalWorkflowInput;
import com.seera.lumi.governance.model.enums.ApprovalStatus;
import com.seera.lumi.governance.repository.ActionParameterMappingRepository;
import com.seera.lumi.governance.repository.AdminActionConfigRepository;
import com.seera.lumi.governance.repository.ApprovalRequestRepository;
import com.seera.lumi.governance.service.external.RuleServiceClient;
import com.seera.lumi.governance.workflow.TemporalApprovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthorityMatrix {

  private final RuleServiceClient ruleServiceClient;
  private final AdminActionConfigRepository actionConfigRepo;
  private final ActionParameterMappingRepository paramMappingRepo;
  private final AuditService auditService;
  private final TemporalApprovalService temporalApprovalService;
  private final ApprovalRequestRepository approvalRequestRepo;
  private final ObjectMapper objectMapper;

  @Cacheable(value = "authorization", key = "#request.action + '-' + #userRole")
  public ActionResponse authorizeAction(ActionRequest request, String userId, String username,
      String userRole, String branchId) {

    log.info("Authorizing action: {} for user: {} with role: {}", request.getAction(), username,
        userRole);

    ActionResponse response = ActionResponse.builder().build();

    // Get action configuration
    AdminActionConfig config = actionConfigRepo.findByActionCode(request.getAction())
        .orElseThrow(() -> new IllegalArgumentException("Unknown action: " + request.getAction()));

    if (!config.getIsActive()) {
      response.setAuthorized(false);
      response.setRequiresApproval(false);
      response.setMessage("Action is currently disabled");
      return response;
    }

    // Build context from request parameters
    Map<String, Object> context = buildRuleContext(request, userId, userRole, branchId);

    // Validate required parameters
    Map<String, Object> validationErrors = validateParameters(request);
    if (!validationErrors.isEmpty()) {
      response.setAuthorized(false);
      response.setRequiresApproval(false);
      response.setMessage("Invalid parameters");
      response.setValidationErrors(validationErrors);
      return response;
    }

    try {
      // Evaluate using rule service
      boolean authorized = ruleServiceClient.evaluateRule(config.getRuleName(), context);

      if (authorized) {
        response.setAuthorized(true);
        response.setRequiresApproval(false);
        response.setMessage("Action authorized");

        auditService.logSuccess(request.getAction(), request.getResourceId(), context,
            config.getHighRisk());

      } else if (config.getRequiresApproval()) {
        response.setAuthorized(false);
        response.setRequiresApproval(true);
        response.setMessage(buildApprovalMessage(request.getAction(), userRole));

      } else {
        response.setAuthorized(false);
        response.setRequiresApproval(false);
        response.setMessage("You are not authorized to perform this action");

        auditService.logFailure(request.getAction(), request.getResourceId(), context,
            "Authorization denied");
      }

    } catch (Exception e) {
      log.error("Error authorizing action", e);
      response.setAuthorized(false);
      response.setRequiresApproval(false);
      response.setMessage("Error validating action: " + e.getMessage());

      auditService.logFailure(request.getAction(), request.getResourceId(), context,
          e.getMessage());
    }

    return response;
  }

  @Transactional
  public ActionResponse requestApproval(ActionRequest request, String userId, String username,
      String userRole, String branchId) {

    log.info("Requesting approval for action: {} by user: {}", request.getAction(), username);

    AdminActionConfig config = actionConfigRepo.findByActionCode(request.getAction())
        .orElseThrow(() -> new IllegalArgumentException("Unknown action: " + request.getAction()));

    if (!config.getRequiresApproval()) {
      throw new IllegalStateException("This action does not support approval workflow");
    }

    // Create approval request
    ApprovalRequest approvalRequest = ApprovalRequest.builder().requestType(request.getAction())
        .requesterUserId(userId).requesterUsername(username).requesterRole(userRole)
        .branchId(branchId).rentalId(request.getResourceId()).reason(request.getReason())
        .status(ApprovalStatus.PENDING).createdAt(LocalDateTime.now())
        .expiresAt(LocalDateTime.now().plusHours(config.getApprovalTimeoutHours())).build();

    try {
      approvalRequest.setRequestDetails(objectMapper.writeValueAsString(request.getParams()));
      approvalRequest.setRequestedValue(extractKeyValue(request));
    } catch (Exception e) {
      approvalRequest.setRequestDetails("{}");
    }

    ApprovalRequest saved = approvalRequestRepo.save(approvalRequest);

    // Start Temporal workflow
    String workflowId = temporalApprovalService
        .startApprovalWorkflow(ApprovalWorkflowInput.builder().approvalRequestId(saved.getId())
            .requestType(request.getAction()).requesterUserId(userId).requesterUsername(username)
            .requesterRole(userRole).branchId(branchId).rentalId(request.getResourceId())
            .requestedValue(saved.getRequestedValue()).reason(request.getReason())
            .requestDetails(request.getParams()).build());

    // Update with workflow ID
    saved.setWorkflowId(workflowId);
    approvalRequestRepo.save(saved);

    return ActionResponse.builder().authorized(false).requiresApproval(true)
        .approvalRequestId(saved.getId()).workflowId(workflowId)
        .message("Approval workflow started. Request ID: " + saved.getId()).build();
  }

  private Map<String, Object> buildRuleContext(ActionRequest request, String userId,
      String userRole, String branchId) {
    Map<String, Object> context = new HashMap<>();
    context.put("userId", userId);
    context.put("userRole", userRole);
    context.put("branchId", branchId);

    List<ActionParameterMapping> mappings = paramMappingRepo.findByActionCode(request.getAction());

    for (ActionParameterMapping mapping : mappings) {
      Object value = request.getParams().get(mapping.getParamKey());
      if (value != null) {
        context.put(mapping.getRuleFieldName(), value);
      }
    }

    context.putAll(request.getParams());
    return context;
  }

  private Map<String, Object> validateParameters(ActionRequest request) {
    Map<String, Object> errors = new HashMap<>();
    List<ActionParameterMapping> mappings = paramMappingRepo.findByActionCode(request.getAction());

    for (ActionParameterMapping mapping : mappings) {
      if (mapping.getIsRequired()) {
        Object value = request.getParams().get(mapping.getParamKey());
        if (value == null) {
          errors.put(mapping.getParamKey(), "Required parameter missing");
        }
      }
    }
    return errors;
  }

  private BigDecimal extractKeyValue(ActionRequest request) {
    for (String key : Arrays.asList("percentage", "amount", "value", "price")) {
      Object value = request.getParams().get(key);
      if (value instanceof Number) {
        return new BigDecimal(value.toString());
      }
    }
    return null;
  }

  private String buildApprovalMessage(String action, String userRole) {
    return String.format(
        "This %s action exceeds your authorization limit as %s. "
            + "Do you want to request approval from your manager?",
        action.replace("_", " ").toLowerCase(), userRole);
  }
}
