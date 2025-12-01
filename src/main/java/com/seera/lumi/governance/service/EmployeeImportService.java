package com.seera.lumi.governance.service;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.opencsv.CSVReader;
import com.seera.lumi.governance.dto.EmployeeCSVRecord;
import com.seera.lumi.governance.entity.Employee;
import com.seera.lumi.governance.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeImportService {

  private final EmployeeRepository employeeRepository;
  private final EmployeeHierarchyService hierarchyService;

  @Transactional
  public Map<String, Object> importEmployeesFromCSV(MultipartFile file) {
    log.info("Starting employee import from CSV: {}", file.getOriginalFilename());

    Map<String, Object> result = new HashMap<>();
    List<EmployeeCSVRecord> records = new ArrayList<>();
    List<String> errors = new ArrayList<>();

    // ----------------------------
    // STEP 1: READ CSV USING OpenCSV
    // ----------------------------
    try (CSVReader csvReader = new CSVReader(new InputStreamReader(file.getInputStream()))) {

      List<String[]> rows = csvReader.readAll();
      int lineNumber = 0;

      for (String[] fields : rows) {
        lineNumber++;

        // Skip header row
        if (lineNumber == 1) {
          continue;
        }

        if (fields.length < 7) {
          errors.add("Line " + lineNumber + " Fields Length " + fields.length
              + ": Invalid format - expected 7 fields");
          log.error("Invalid CSV line {} → {}", lineNumber, Arrays.toString(fields));
          continue;
        }

        EmployeeCSVRecord record = new EmployeeCSVRecord();
        record.setSuccessFactorsId(fields[0].trim());
        record.setEmail(fields[1].trim());
        record.setFullName(fields[2].trim());
        record.setFirstName(fields[3].trim());
        record.setLastName(fields[4].trim());
        record.setDepartment(fields[5].trim());
        record.setTitle(fields[6].trim());

        records.add(record);
      }

    } catch (Exception e) {
      log.error("Error reading CSV file", e);
      result.put("success", false);
      result.put("error", "CSV read error: " + e.getMessage());
      return result; // Stop here because CSV read failed
    }

    log.info("Parsed {} employee records from CSV", records.size());

    // ----------------------------
    // STEP 2: SAVE EMPLOYEES
    // ----------------------------
    int created = 0;
    int updated = 0;

    for (EmployeeCSVRecord record : records) {

      Employee employee = employeeRepository.findBySuccessFactorsId(record.getSuccessFactorsId())
          .orElse(new Employee());


      boolean isNew = (employee.getId() == null);

      log.info("isNewEmployee? {} Employee {} ", isNew, employee);


      employee.setSuccessFactorsId(record.getSuccessFactorsId());
      employee.setEmail(record.getEmail());
      employee.setFullName(record.getFullName());
      employee.setFirstName(record.getFirstName());
      employee.setLastName(record.getLastName());
      employee.setDepartment(record.getDepartment());
      employee.setTitle(record.getTitle());
      employee.setIsActive(true);

      employeeRepository.save(employee);

      if (employee.getId() != null && employeeRepository.existsById(employee.getId())) {
        created++; // adjust logic as needed
      }

    }

    log.info("Import complete: {} created, {} updated", created, updated);

    result.put("success", true);
    result.put("totalRecords", records.size());
    result.put("created", created);
    result.put("updated", updated);
    result.put("errors", errors);

    return result;
  }

  // -------------------------------------------------------------------
  // Other methods unchanged
  // -------------------------------------------------------------------
  @Transactional
  public void assignManagersFromTitles() {
    log.info("Starting automatic manager assignment based on titles");

    Map<Integer, List<String>> levelTitles =
        Map.of(0, List.of("CEO", "Chief Executive", "President"), 1,
            List.of("Chief", "EVP", "Executive Vice President"), 2,
            List.of("SVP", "Senior Vice President", "Vice President", "VP"), 3,
            List.of("Director", "Regional Manager"), 4, List.of("Manager", "Supervisor"), 5,
            List.of("Team Lead", "Senior Specialist"), 6,
            List.of("Specialist", "Officer", "Coordinator"), 7,
            List.of("Staff", "Assistant", "Associate"));

    List<Employee> allEmployees = employeeRepository.findAll();

    // Assign levels
    for (Employee emp : allEmployees) {
      Integer level = determineLevel(emp.getTitle(), levelTitles);
      emp.setLevel(level);
    }
    employeeRepository.saveAll(allEmployees);

    // Assign managers
    for (Employee emp : allEmployees) {
      if (emp.getLevel() > 0 && emp.getManager() == null) {
        List<Employee> potentialManagers =
            allEmployees.stream().filter(e -> e.getDepartment().equals(emp.getDepartment()))
                .filter(e -> e.getLevel() < emp.getLevel())
                .sorted(Comparator.comparing(Employee::getLevel).reversed())
                .collect(Collectors.toList());

        if (!potentialManagers.isEmpty()) {
          emp.setManager(potentialManagers.get(0));
          log.info("Assigned {} as manager of {}", potentialManagers.get(0).getFullName(),
              emp.getFullName());
        }
      }
    }

    employeeRepository.saveAll(allEmployees);

    hierarchyService.rebuildAllHierarchyPaths();

    log.info("Manager assignment complete");
  }

  private Integer determineLevel(String title, Map<Integer, List<String>> levelTitles) {
    if (title == null)
      return 7;

    String titleLower = title.toLowerCase();

    for (Map.Entry<Integer, List<String>> entry : levelTitles.entrySet()) {
      for (String keyword : entry.getValue()) {
        if (titleLower.contains(keyword.toLowerCase())) {
          return entry.getKey();
        }
      }
    }
    return 7;
  }
}
