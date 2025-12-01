package com.seera.lumi.governance.controller;

import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.seera.lumi.governance.dto.ActionRequest;
import com.seera.lumi.governance.dto.ActionResponse;
import com.seera.lumi.governance.service.AuthorityMatrix;
import com.seera.lumi.governance.service.external.AdminServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/actions")
@RequiredArgsConstructor
@Slf4j
public class ActionController {

  private final AuthorityMatrix authorityMatrix;
  private final AdminServiceClient adminServiceClient;

  @PostMapping("/check")
  public ResponseEntity<ActionResponse> checkAuthorization(@RequestBody ActionRequest request,
      Authentication authentication) {

    log.info("Checking authorization for action: {} by user: {}", request.getAction(),
        authentication.getName());

    ActionResponse response = authorityMatrix.authorizeAction(request, getUserId(authentication),
        authentication.getName(), getUserRole(authentication), getBranchId(authentication));

    return ResponseEntity.ok(response);
  }

  @PostMapping("/execute")
  public ResponseEntity<String> executeAction(@RequestBody ActionRequest request,
      Authentication authentication) {

    log.info("Executing action: {} by user: {}", request.getAction(), authentication.getName());

    // Check authorization first
    ActionResponse authResponse =
        authorityMatrix.authorizeAction(request, getUserId(authentication),
            authentication.getName(), getUserRole(authentication), getBranchId(authentication));

    if (!authResponse.isAuthorized()) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .body("Not authorized: " + authResponse.getMessage());
    }

    // Execute the action
    try {
      executeActionByType(request);
      return ResponseEntity.ok("Action executed successfully");
    } catch (Exception e) {
      log.error("Error executing action", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Error: " + e.getMessage());
    }
  }

  @PostMapping("/request-approval")
  public ResponseEntity<ActionResponse> requestApproval(@RequestBody ActionRequest request,
      Authentication authentication) {

    log.info("Requesting approval for action: {} by user: {}", request.getAction(),
        authentication.getName());

    try {
      ActionResponse response = authorityMatrix.requestApproval(request, getUserId(authentication),
          authentication.getName(), getUserRole(authentication), getBranchId(authentication));

      return ResponseEntity.ok(response);
    } catch (Exception e) {
      log.error("Error requesting approval", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ActionResponse.builder()
          .authorized(false).requiresApproval(false).message("Error: " + e.getMessage()).build());
    }
  }

  private void executeActionByType(ActionRequest request) {
    switch (request.getAction()) {
      case "GIVE_WAIVER":
        BigDecimal percentage = new BigDecimal(request.getParams().get("percentage").toString());
        adminServiceClient.giveWaiver(request.getResourceId(), percentage, request.getReason());
        break;

      case "UPGRADE_CAR":
        String fromGroup = (String) request.getParams().get("fromGroup");
        String toGroup = (String) request.getParams().get("toGroup");
        adminServiceClient.upgradeCarWithoutCharge(request.getResourceId(), fromGroup, toGroup);
        break;

      default:
        throw new IllegalArgumentException("Unsupported action: " + request.getAction());
    }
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

