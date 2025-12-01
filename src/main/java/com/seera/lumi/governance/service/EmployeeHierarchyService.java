package com.seera.lumi.governance.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.seera.lumi.governance.dto.EmployeeDTO;
import com.seera.lumi.governance.dto.EmployeeHierarchyDTO;
import com.seera.lumi.governance.entity.Employee;
import com.seera.lumi.governance.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeHierarchyService {

  private final EmployeeRepository employeeRepository;

  /**
   * Get complete hierarchy for an employee
   */
  public EmployeeHierarchyDTO getEmployeeHierarchy(String email) {
    Employee employee = employeeRepository.findByEmail(email)
        .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + email));

    return EmployeeHierarchyDTO.builder().employee(toDTO(employee))
        .managers(getAllManagers(employee)).directReports(getDirectReports(employee))
        .allSubordinates(getAllSubordinates(employee))
        .totalSubordinateCount(countAllSubordinates(employee)).build();
  }

  /**
   * Get all managers from direct manager to CEO
   */
  public List<EmployeeDTO> getAllManagers(Employee employee) {
    List<EmployeeDTO> managers = new ArrayList<>();
    Employee current = employee.getManager();

    while (current != null) {
      managers.add(toDTO(current));
      current = current.getManager();
    }

    return managers;
  }

  /**
   * Get direct reports
   */
  public List<EmployeeDTO> getDirectReports(Employee employee) {
    return employeeRepository.findByManagerId(employee.getId()).stream().map(this::toDTO)
        .collect(Collectors.toList());
  }

  /**
   * Get all subordinates recursively
   */
  public List<EmployeeDTO> getAllSubordinates(Employee employee) {
    List<EmployeeDTO> subordinates = new ArrayList<>();
    collectSubordinates(employee, subordinates);
    return subordinates;
  }

  private void collectSubordinates(Employee employee, List<EmployeeDTO> result) {
    List<Employee> directReports = employeeRepository.findByManagerId(employee.getId());

    for (Employee report : directReports) {
      result.add(toDTO(report));
      collectSubordinates(report, result); // Recursive
    }
  }

  /**
   * Count total subordinates
   */
  public int countAllSubordinates(Employee employee) {
    return getAllSubordinates(employee).size();
  }

  /**
   * Get organizational tree (complete hierarchy)
   */
  public List<EmployeeDTO> getOrganizationalTree() {
    List<Employee> topLevel = employeeRepository.findTopLevelEmployees();
    return topLevel.stream().map(this::buildTreeNode).collect(Collectors.toList());
  }

  private EmployeeDTO buildTreeNode(Employee employee) {
    EmployeeDTO dto = toDTO(employee);

    List<Employee> directReports = employeeRepository.findByManagerId(employee.getId());
    List<EmployeeDTO> reportDTOs = directReports.stream().map(this::buildTreeNode) // Recursive
        .collect(Collectors.toList());

    dto.setDirectReports(reportDTOs);
    return dto;
  }

  /**
   * Find common manager between two employees
   */
  public EmployeeDTO findCommonManager(String email1, String email2) {
    Employee emp1 = employeeRepository.findByEmail(email1)
        .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + email1));
    Employee emp2 = employeeRepository.findByEmail(email2)
        .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + email2));

    Set<Long> managers1 = getAllManagerIds(emp1);

    Employee current = emp2.getManager();
    while (current != null) {
      if (managers1.contains(current.getId())) {
        return toDTO(current);
      }
      current = current.getManager();
    }

    return null;
  }

  private Set<Long> getAllManagerIds(Employee employee) {
    Set<Long> ids = new HashSet<>();
    Employee current = employee.getManager();

    while (current != null) {
      ids.add(current.getId());
      current = current.getManager();
    }

    return ids;
  }

  /**
   * Rebuild hierarchy paths for all employees
   */
  @Transactional
  public void rebuildAllHierarchyPaths() {
    log.info("Rebuilding all hierarchy paths");

    List<Employee> allEmployees = employeeRepository.findAll();

    for (Employee emp : allEmployees) {
      String path = buildHierarchyPath(emp);
      emp.setHierarchyPath(path);
    }

    employeeRepository.saveAll(allEmployees);
    log.info("Hierarchy paths rebuilt for {} employees", allEmployees.size());
  }

  private String buildHierarchyPath(Employee employee) {
    List<Long> path = new ArrayList<>();
    Employee current = employee;

    while (current != null) {
      path.add(0, current.getId()); // Add to beginning
      current = current.getManager();
    }

    return path.stream().map(String::valueOf).collect(Collectors.joining("/"));
  }


  /**
   * Search employees by name or email
   */
  public List<EmployeeDTO> searchEmployees(String query) {
    List<Employee> employees = employeeRepository.findAll().stream().filter(e -> e.getIsActive())
        .filter(e -> e.getFullName().toLowerCase().contains(query.toLowerCase())
            || e.getEmail().toLowerCase().contains(query.toLowerCase())
            || (e.getFirstName() != null
                && e.getFirstName().toLowerCase().contains(query.toLowerCase()))
            || (e.getLastName() != null
                && e.getLastName().toLowerCase().contains(query.toLowerCase())))
        .collect(Collectors.toList());

    return employees.stream().map(this::toDTO).collect(Collectors.toList());
  }

  /**
   * Get employee statistics
   */
  public Map<String, Object> getStatistics() {
    List<Employee> allEmployees = employeeRepository.findAll().stream()
        .filter(Employee::getIsActive).collect(Collectors.toList());

    Map<String, Long> byDepartment = allEmployees.stream()
        .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));

    Map<Integer, Long> byLevel = allEmployees.stream()
        .collect(Collectors.groupingBy(Employee::getLevel, Collectors.counting()));

    long withoutManager = allEmployees.stream().filter(e -> e.getManager() == null).count();

    return Map.of("totalEmployees", allEmployees.size(), "byDepartment", byDepartment, "byLevel",
        byLevel, "employeesWithoutManager", withoutManager);
  }

  /**
   * Check if employee1 reports to employee2 (directly or indirectly)
   */
  public boolean reportsTo(String email1, String email2) {
    Employee emp1 = employeeRepository.findByEmail(email1).orElse(null);
    Employee emp2 = employeeRepository.findByEmail(email2).orElse(null);

    if (emp1 == null || emp2 == null)
      return false;

    Employee current = emp1.getManager();
    while (current != null) {
      if (current.getId().equals(emp2.getId())) {
        return true;
      }
      current = current.getManager();
    }

    return false;
  }

  /**
   * Get employees by department with hierarchy
   */
  public List<EmployeeDTO> getEmployeesByDepartment(String department) {
    return employeeRepository.findByDepartment(department).stream().map(this::toDTO)
        .sorted(Comparator.comparing(EmployeeDTO::getLevel)).collect(Collectors.toList());
  }

  private EmployeeDTO toDTO(Employee employee) {
    return EmployeeDTO.builder().id(employee.getId())
        .successFactorsId(employee.getSuccessFactorsId()).email(employee.getEmail())
        .fullName(employee.getFullName()).firstName(employee.getFirstName())
        .lastName(employee.getLastName()).department(employee.getDepartment())
        .title(employee.getTitle())
        .managerId(employee.getManager() != null ? employee.getManager().getId() : null)
        .managerName(employee.getManager() != null ? employee.getManager().getFullName() : null)
        .level(employee.getLevel()).build();
  }
}
