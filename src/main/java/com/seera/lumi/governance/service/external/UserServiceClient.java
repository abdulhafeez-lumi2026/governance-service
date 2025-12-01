package com.seera.lumi.governance.service.external;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import com.seera.lumi.governance.dto.User;

@FeignClient(name = "user-service", url = "${external-services.user-service.url}")
public interface UserServiceClient {

  @GetMapping("/api/users/by-branch-and-roles")
  List<User> getUsersByBranchAndRoles(@RequestParam String branchId,
      @RequestParam List<String> roles);

  @GetMapping("/api/users/{userId}")
  User getUserById(@PathVariable String userId);
}
