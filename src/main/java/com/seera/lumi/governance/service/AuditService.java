package com.seera.lumi.governance.service;

import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seera.lumi.governance.entity.AuditLog;
import com.seera.lumi.governance.model.enums.AuditStatus;
import com.seera.lumi.governance.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

  private final AuditLogRepository auditLogRepository;
  private final ObjectMapper objectMapper;

  public void logSuccess(String action, String resource, Map<String, Object> context,
      boolean highRisk) {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();

    AuditLog auditLog = AuditLog.builder().userId((String) context.get("userId"))
        .username(auth != null ? auth.getName() : "system")
        .userRole((String) context.get("userRole")).action(action).resource(resource)
        .details(serializeDetails(context)).branchId((String) context.get("branchId"))
        .ipAddress(getCurrentIpAddress()).timestamp(LocalDateTime.now()).status(AuditStatus.SUCCESS)
        .requiresReview(highRisk).build();

    auditLogRepository.save(auditLog);
    log.info("Audit log created: action={}, resource={}, user={}", action, resource,
        auditLog.getUsername());
  }

  public void logFailure(String action, String resource, Map<String, Object> context,
      String error) {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();

    AuditLog auditLog = AuditLog.builder().userId((String) context.get("userId"))
        .username(auth != null ? auth.getName() : "system")
        .userRole((String) context.get("userRole")).action(action).resource(resource)
        .details(serializeDetails(context)).branchId((String) context.get("branchId"))
        .ipAddress(getCurrentIpAddress()).timestamp(LocalDateTime.now()).status(AuditStatus.FAILURE)
        .errorMessage(error).build();

    auditLogRepository.save(auditLog);
    log.warn("Audit log created for failure: action={}, error={}", action, error);
  }

  private String getCurrentIpAddress() {
    ServletRequestAttributes attrs =
        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
    if (attrs != null) {
      HttpServletRequest request = attrs.getRequest();
      String ip = request.getHeader("X-Forwarded-For");
      return (ip != null && !ip.isEmpty()) ? ip : request.getRemoteAddr();
    }
    return "unknown";
  }

  private String serializeDetails(Object details) {
    try {
      return objectMapper.writeValueAsString(details);
    } catch (Exception e) {
      return String.valueOf(details);
    }
  }
}
