package com.seera.lumi.governance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.seera.lumi.governance.entity.Employee;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

  Optional<Employee> findBySuccessFactorsId(String successFactorsId);

  Optional<Employee> findByEmail(String email);

  List<Employee> findByManagerId(Long managerId);

  List<Employee> findByDepartment(String department);

  @Query("SELECT e FROM Employee e WHERE e.manager IS NULL AND e.isActive = true")
  List<Employee> findTopLevelEmployees();

  @Query("SELECT e FROM Employee e WHERE e.hierarchyPath LIKE CONCAT(:path, '%') AND e.isActive = true")
  List<Employee> findAllInHierarchy(String path);

  @Query("SELECT e FROM Employee e WHERE e.level = :level AND e.isActive = true")
  List<Employee> findByLevel(Integer level);

  @Query("SELECT e FROM Employee e WHERE e.title LIKE %:title% AND e.isActive = true")
  List<Employee> findByTitleContaining(String title);
}
