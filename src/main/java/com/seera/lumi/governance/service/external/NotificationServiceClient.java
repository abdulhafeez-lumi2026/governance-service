package com.seera.lumi.governance.service.external;

import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification-service", url = "${external-services.notification-service.url}")
public interface NotificationServiceClient {

  @PostMapping("/api/notifications/send")
  void sendNotification(@RequestBody Map<String, Object> notification);
}
