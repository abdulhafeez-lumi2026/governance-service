package com.seera.lumi.governance.service.external;

import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "rule-service", url = "${external-services.rule-service.url}")
public interface RuleServiceClient {

  @PostMapping("/api/rules/evaluate")
  boolean evaluateRule(@RequestParam String ruleName, @RequestBody Map<String, Object> context);
}

