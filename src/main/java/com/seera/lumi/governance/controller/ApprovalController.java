package com.seera.lumi.governance.controller;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seera.lumi.governance.dto.ApprovalRequestDTO;
import com.seera.lumi.governance.entity.ApprovalRequest;
import com.seera.lumi.governance.model.ApprovalDecision;
import com.seera.lumi.governance.model.ApprovalWorkflowState;
import com.seera.lumi.governance.model.enums.ApprovalStatus;
import com.seera.lumi.governance.repository.ApprovalRequestRepository;
import com.seera.lumi.governance.service.RoleHierarchyService;
import com.seera.lumi.governance.workflow.TemporalApprovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
@Slf4j
public class ApprovalController {

  private final TemporalApprovalService temporalApprovalService;
  private final RoleHierarchyService roleHierarchyService;
  private final ApprovalRequestRepository approvalRequestRepo;
  private final ObjectMapper objectMapper;

  @GetMapping("/pending")
  public ResponseEntity<List<ApprovalRequestDTO>> getPendingApprovals(
      Authentication authentication) {

    String userId = getUserId(authentication);
    String userRole = getUserRole(authentication);
    String branchId = getBranchId(authentication);

    log.info("Getting pending approvals for user: {} with role: {}", userId, userRole);

    // Get all roles this user can approve
    List<String> canApproveForRoles =
        Arrays.asList("BRANCH_STAFF", "BRANCH_MANAGER", "BRANCH_SUPERVISOR");

    List<ApprovalRequest> requests =
        approvalRequestRepo.findPendingRequestsForRoles(branchId, canApproveForRoles);

    // Filter by approval authority
    List<ApprovalRequestDTO> result = requests.stream()
        .filter(req -> roleHierarchyService.canUserApprove(userRole, req.getRequesterRole()))
        .map(this::toDTO).collect(Collectors.toList());

    log.info("Found {} pending approval requests", result.size());
    return ResponseEntity.ok(result);
  }

  @GetMapping("/my-requests")
  public ResponseEntity<List<ApprovalRequestDTO>> getMyRequests(Authentication authentication) {

    String userId = getUserId(authentication);

    log.info("Getting requests for user: {}", userId);

    List<ApprovalRequest> requests =
        approvalRequestRepo.findByRequesterUserIdAndStatus(userId, ApprovalStatus.PENDING);

    List<ApprovalRequestDTO> result =
        requests.stream().map(this::toDTO).collect(Collectors.toList());

    return ResponseEntity.ok(result);
  }

  @PostMapping("/{requestId}/approve")
  public ResponseEntity<String> approveRequest(@PathVariable Long requestId,
      @RequestBody(required = false) Map<String, String> body, Authentication authentication) {

    String userId = getUserId(authentication);
    String userRole = getUserRole(authentication);
    String comments = body != null ? body.getOrDefault("comments", "") : "";

    log.info("User {} approving request {}", userId, requestId);

    // Validate user can approve
    ApprovalRequest request = approvalRequestRepo.findById(requestId)
        .orElseThrow(() -> new IllegalArgumentException("Request not found"));

    if (!roleHierarchyService.canUserApprove(userRole, request.getRequesterRole())) {
      return ResponseEntity.status(403).body("Not authorized to approve this request");
    }

    ApprovalDecision decision = ApprovalDecision.builder().approverId(userId).approverRole(userRole)
        .comments(comments).decidedAt(LocalDateTime.now()).build();

    temporalApprovalService.approveRequest(requestId, decision);

    return ResponseEntity.ok("Approval sent to workflow");
  }

  @PostMapping("/{requestId}/reject")
  public ResponseEntity<String> rejectRequest(@PathVariable Long requestId,
      @RequestBody(required = false) Map<String, String> body, Authentication authentication) {

    String userId = getUserId(authentication);
    String userRole = getUserRole(authentication);
    String comments = body != null ? body.getOrDefault("comments", "") : "";

    log.info("User {} rejecting request {}", userId, requestId);

    // Validate user can reject
    ApprovalRequest request = approvalRequestRepo.findById(requestId)
        .orElseThrow(() -> new IllegalArgumentException("Request not found"));

    if (!roleHierarchyService.canUserApprove(userRole, request.getRequesterRole())) {
      return ResponseEntity.status(403).body("Not authorized to reject this request");
    }

    ApprovalDecision decision = ApprovalDecision.builder().approverId(userId).approverRole(userRole)
        .comments(comments).decidedAt(LocalDateTime.now()).build();

    temporalApprovalService.rejectRequest(requestId, decision);

    return ResponseEntity.ok("Rejection sent to workflow");
  }

  @GetMapping("/{requestId}/status")
  public ResponseEntity<Map<String, Object>> getRequestStatus(@PathVariable Long requestId) {

    String status = temporalApprovalService.getWorkflowStatus(requestId);
    ApprovalWorkflowState state = temporalApprovalService.getWorkflowState(requestId);

    Map<String, Object> response = new HashMap<>();
    response.put("status", status);
    response.put("state", state);

    return ResponseEntity.ok(response);
  }

  private ApprovalRequestDTO toDTO(ApprovalRequest request) {
    Map<String, Object> details = new HashMap<>();
    try {
      if (request.getRequestDetails() != null) {
        details = objectMapper.readValue(request.getRequestDetails(), Map.class);
      }
    } catch (Exception e) {
      log.warn("Error parsing request details", e);
    }

    return ApprovalRequestDTO.builder().id(request.getId()).requestType(request.getRequestType())
        .requesterUsername(request.getRequesterUsername()).requesterRole(request.getRequesterRole())
        .branchId(request.getBranchId()).rentalId(request.getRentalId())
        .requestedValue(request.getRequestedValue()).reason(request.getReason())
        .status(request.getStatus().name()).createdAt(request.getCreatedAt())
        .approverComments(request.getApproverComments()).requestDetails(details).build();
  }

  private String getUserId(Authentication auth) {
    if (auth.getPrincipal() instanceof Jwt) {
      return ((Jwt) auth.getPrincipal()).getSubject();
    }
    return auth.getName();
  }

  private String getUserRole(Authentication auth) {
    return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
        .filter(a -> a.startsWith("BRANCH_") || a.startsWith("ROLE_BRANCH_")).findFirst()
        .map(a -> a.replace("ROLE_", "")).orElse("UNKNOWN");
  }

  private String getBranchId(Authentication auth) {
    if (auth.getPrincipal() instanceof Jwt) {
      return ((Jwt) auth.getPrincipal()).getClaimAsString("branch_id");
    }
    return null;
  }
}
