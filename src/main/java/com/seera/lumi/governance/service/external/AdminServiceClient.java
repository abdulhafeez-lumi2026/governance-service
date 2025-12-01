package com.seera.lumi.governance.service.external;

import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "admin-service", url = "${external-services.admin-service.url}")
public interface AdminServiceClient {

  @PostMapping("/api/admin/waiver")
  void giveWaiver(@RequestParam String rentalId, @RequestParam BigDecimal percentage,
      @RequestParam String reason);

  @PostMapping("/api/admin/upgrade")
  void upgradeCarWithoutCharge(@RequestParam String rentalId, @RequestParam String fromGroup,
      @RequestParam String toGroup);
}
