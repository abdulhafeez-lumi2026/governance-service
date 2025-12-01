// ============= COMPLETE EMPLOYEE CONTROLLER =============
package com.seera.lumi.governance.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.seera.lumi.governance.dto.EmployeeDTO;
import com.seera.lumi.governance.dto.EmployeeHierarchyDTO;
import com.seera.lumi.governance.service.EmployeeHierarchyService;
import com.seera.lumi.governance.service.EmployeeImportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
@Slf4j
public class EmployeeController {

  private final EmployeeImportService importService;
  private final EmployeeHierarchyService hierarchyService;

  /**
   * Import employees from CSV file
   * 
   * CSV Format: successFactorsId||email||fullName||firstName||lastName||department||title
   * 
   * Example: POST /api/v1/employees/import Content-Type: multipart/form-data file: employees.csv
   */
  @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Map<String, Object>> importEmployees(
      @RequestParam("file") MultipartFile file) {

    log.info("User {} importing employees from CSV: {}", file.getOriginalFilename());

    // Validate file
    if (file.isEmpty()) {
      return ResponseEntity.badRequest().body(Map.of("success", false, "error", "File is empty"));
    }

    // Validate file type
    String filename = file.getOriginalFilename();
    if (filename == null || !filename.toLowerCase().endsWith(".csv")) {
      return ResponseEntity.badRequest()
          .body(Map.of("success", false, "error", "Only CSV files are accepted"));
    }

    // Validate file size (max 10MB)
    if (file.getSize() > 10 * 1024 * 1024) {
      return ResponseEntity.badRequest()
          .body(Map.of("success", false, "error", "File size exceeds 10MB limit"));
    }

    try {
      Map<String, Object> result = importService.importEmployeesFromCSV(file);

      if ((Boolean) result.get("success")) {
        return ResponseEntity.ok(result);
      } else {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
      }

    } catch (Exception e) {
      log.error("Error importing employees", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("success", false, "error", "Failed to import employees: " + e.getMessage()));
    }
  }

  /**
   * Auto-assign managers based on titles and departments
   * 
   * This analyzes job titles and organizational structure to automatically assign reporting
   * relationships.
   * 
   * Example: POST /api/v1/employees/assign-managers
   */
  @PostMapping("/assign-managers")
  @PreAuthorize("hasAnyRole('ADMIN', 'HR_MANAGER')")
  public ResponseEntity<Map<String, Object>> assignManagers(Authentication authentication) {

    log.info("User {} triggering auto-assign managers", authentication.getName());

    try {
      importService.assignManagersFromTitles();

      return ResponseEntity
          .ok(Map.of("success", true, "message", "Managers assigned successfully"));

    } catch (Exception e) {
      log.error("Error assigning managers", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("success", false, "error", "Failed to assign managers: " + e.getMessage()));
    }
  }

  /**
   * Rebuild all hierarchy paths
   * 
   * This recalculates the hierarchy_path field for all employees. Should be run after bulk updates
   * or data fixes.
   * 
   * Example: POST /api/v1/employees/rebuild-hierarchy
   */
  @PostMapping("/rebuild-hierarchy")
  @PreAuthorize("hasAnyRole('ADMIN', 'HR_MANAGER')")
  public ResponseEntity<Map<String, Object>> rebuildHierarchy(Authentication authentication) {

    log.info("User {} rebuilding hierarchy paths", authentication.getName());

    try {
      hierarchyService.rebuildAllHierarchyPaths();

      return ResponseEntity
          .ok(Map.of("success", true, "message", "Hierarchy paths rebuilt successfully"));

    } catch (Exception e) {
      log.error("Error rebuilding hierarchy", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
          Map.of("success", false, "error", "Failed to rebuild hierarchy: " + e.getMessage()));
    }
  }

  /**
   * Get employee hierarchy for current user
   * 
   * Returns complete hierarchy including: - Employee details - All managers (direct to CEO) -
   * Direct reports - All subordinates
   * 
   * Example: GET /api/v1/employees/my-hierarchy
   */
  @GetMapping("/my-hierarchy")
  public ResponseEntity<EmployeeHierarchyDTO> getMyHierarchy(Authentication authentication) {

    String email = getEmail(authentication);
    log.info("Getting hierarchy for user: {}", email);

    try {
      EmployeeHierarchyDTO hierarchy = hierarchyService.getEmployeeHierarchy(email);
      return ResponseEntity.ok(hierarchy);

    } catch (IllegalArgumentException e) {
      log.warn("Employee not found: {}", email);
      return ResponseEntity.notFound().build();

    } catch (Exception e) {
      log.error("Error getting hierarchy", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Get employee hierarchy by email
   * 
   * Admin/HR can query any employee's hierarchy
   * 
   * Example: GET /api/v1/employees/ali.hassan@lumirental.com/hierarchy
   */
  @GetMapping("/{email}/hierarchy")
  @PreAuthorize("hasAnyRole('ADMIN', 'HR_MANAGER', 'BRANCH_MANAGER')")
  public ResponseEntity<EmployeeHierarchyDTO> getEmployeeHierarchy(@PathVariable String email,
      Authentication authentication) {

    log.info("User {} querying hierarchy for: {}", authentication.getName(), email);

    try {
      EmployeeHierarchyDTO hierarchy = hierarchyService.getEmployeeHierarchy(email);
      return ResponseEntity.ok(hierarchy);

    } catch (IllegalArgumentException e) {
      log.warn("Employee not found: {}", email);
      return ResponseEntity.notFound().build();

    } catch (Exception e) {
      log.error("Error getting hierarchy", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Get organizational tree
   * 
   * Returns the complete organizational structure starting from top-level executives, with nested
   * direct reports at each level.
   * 
   * Example: GET /api/v1/employees/org-tree
   */
  @GetMapping("/org-tree")
  @PreAuthorize("hasAnyRole('ADMIN', 'HR_MANAGER', 'EXECUTIVE')")
  public ResponseEntity<List<EmployeeDTO>> getOrganizationalTree() {

    log.info("Getting organizational tree");

    try {
      List<EmployeeDTO> tree = hierarchyService.getOrganizationalTree();
      return ResponseEntity.ok(tree);

    } catch (Exception e) {
      log.error("Error getting org tree", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Get employees by department
   * 
   * Returns all employees in a specific department, sorted by hierarchy level
   * 
   * Example: GET /api/v1/employees/department/West Regional Rental
   */
  @GetMapping("/department/{department}")
  public ResponseEntity<List<EmployeeDTO>> getEmployeesByDepartment(@PathVariable String department,
      Authentication authentication) {

    log.info("Getting employees for department: {}", department);

    try {
      List<EmployeeDTO> employees = hierarchyService.getEmployeesByDepartment(department);
      return ResponseEntity.ok(employees);

    } catch (Exception e) {
      log.error("Error getting employees by department", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Get all direct reports for current user
   * 
   * Returns list of employees who directly report to the current user
   * 
   * Example: GET /api/v1/employees/my-direct-reports
   */
  @GetMapping("/my-direct-reports")
  public ResponseEntity<List<EmployeeDTO>> getMyDirectReports(Authentication authentication) {

    String email = getEmail(authentication);
    log.info("Getting direct reports for: {}", email);

    try {
      EmployeeHierarchyDTO hierarchy = hierarchyService.getEmployeeHierarchy(email);
      return ResponseEntity.ok(hierarchy.getDirectReports());

    } catch (IllegalArgumentException e) {
      log.warn("Employee not found: {}", email);
      return ResponseEntity.notFound().build();

    } catch (Exception e) {
      log.error("Error getting direct reports", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Get all subordinates for current user
   * 
   * Returns complete list of employees who report to current user (directly or indirectly)
   * 
   * Example: GET /api/v1/employees/my-subordinates
   */
  @GetMapping("/my-subordinates")
  public ResponseEntity<List<EmployeeDTO>> getMySubordinates(Authentication authentication) {

    String email = getEmail(authentication);
    log.info("Getting all subordinates for: {}", email);

    try {
      EmployeeHierarchyDTO hierarchy = hierarchyService.getEmployeeHierarchy(email);
      return ResponseEntity.ok(hierarchy.getAllSubordinates());

    } catch (IllegalArgumentException e) {
      log.warn("Employee not found: {}", email);
      return ResponseEntity.notFound().build();

    } catch (Exception e) {
      log.error("Error getting subordinates", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Check if employee1 reports to employee2
   * 
   * Example: GET
   * /api/v1/employees/reports-to?employee1=ali.staff@lumi.com&employee2=fatima.manager@lumi.com
   * 
   * Response: { "reportsTo": true }
   */
  @GetMapping("/reports-to")
  public ResponseEntity<Map<String, Boolean>> checkReportsTo(@RequestParam String employee1,
      @RequestParam String employee2) {

    log.info("Checking if {} reports to {}", employee1, employee2);

    try {
      boolean reportsTo = hierarchyService.reportsTo(employee1, employee2);
      return ResponseEntity.ok(Map.of("reportsTo", reportsTo));

    } catch (Exception e) {
      log.error("Error checking reporting relationship", e);
      return ResponseEntity.ok(Map.of("reportsTo", false));
    }
  }

  /**
   * Find common manager between two employees
   * 
   * Example: GET /api/v1/employees/common-manager?employee1=ali@lumi.com&employee2=mazen@lumi.com
   */
  @GetMapping("/common-manager")
  public ResponseEntity<EmployeeDTO> findCommonManager(@RequestParam String employee1,
      @RequestParam String employee2) {

    log.info("Finding common manager between {} and {}", employee1, employee2);

    try {
      EmployeeDTO manager = hierarchyService.findCommonManager(employee1, employee2);

      if (manager != null) {
        return ResponseEntity.ok(manager);
      } else {
        return ResponseEntity.notFound().build();
      }

    } catch (Exception e) {
      log.error("Error finding common manager", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Search employees by name or email
   * 
   * Example: GET /api/v1/employees/search?query=ahmed
   */
  @GetMapping("/search")
  public ResponseEntity<List<EmployeeDTO>> searchEmployees(@RequestParam String query) {

    log.info("Searching employees with query: {}", query);

    try {
      List<EmployeeDTO> employees = hierarchyService.searchEmployees(query);
      return ResponseEntity.ok(employees);

    } catch (Exception e) {
      log.error("Error searching employees", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Get employee statistics
   * 
   * Returns counts by department, level, etc.
   * 
   * Example: GET /api/v1/employees/statistics
   */
  @GetMapping("/statistics")
  @PreAuthorize("hasAnyRole('ADMIN', 'HR_MANAGER')")
  public ResponseEntity<Map<String, Object>> getEmployeeStatistics() {

    log.info("Getting employee statistics");

    try {
      Map<String, Object> stats = hierarchyService.getStatistics();
      return ResponseEntity.ok(stats);

    } catch (Exception e) {
      log.error("Error getting statistics", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  // ============= HELPER METHODS =============

  private String getEmail(Authentication auth) {
    if (auth.getPrincipal() instanceof Jwt) {
      Jwt jwt = (Jwt) auth.getPrincipal();
      String email = jwt.getClaim("email");
      if (email != null) {
        return email;
      }
    }
    return auth.getName();
  }

}

