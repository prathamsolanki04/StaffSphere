package com.staffsphere.repository;

import com.staffsphere.entity.Employee;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Integer> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    /**
     * Searches by first name, last name, full name or email and optionally filters by exact department.
     * Empty strings act as "no filter" so the same query supports listing, search and filtering.
     */
    @Query("SELECT e FROM Employee e " +
            "WHERE (:keyword = '' " +
            "   OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "   OR LOWER(e.lastName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "   OR LOWER(e.email) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "   OR LOWER(CONCAT(e.firstName, ' ', e.lastName)) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "AND (:department = '' OR LOWER(e.department) = LOWER(:department)) " +
            "ORDER BY e.id DESC")
    List<Employee> findByFilters(@Param("keyword") String keyword,
                                 @Param("department") String department);

    @Query("SELECT DISTINCT e.department FROM Employee e ORDER BY e.department")
    List<String> findDistinctDepartments();

    @Query("SELECT COUNT(DISTINCT e.department) FROM Employee e")
    long countDistinctDepartments();

    @Query("SELECT COALESCE(AVG(e.salary), 0) FROM Employee e")
    BigDecimal findAverageSalary();

    @Query("SELECT COALESCE(SUM(e.salary), 0) FROM Employee e")
    BigDecimal findTotalPayroll();

    @Query("SELECT COUNT(e) FROM Employee e WHERE e.joiningDate >= :since")
    long countJoinedSince(@Param("since") LocalDate since);

    @Query("SELECT e.department AS department, " +
            "COUNT(e) AS employeeCount, " +
            "COALESCE(AVG(e.salary), 0) AS averageSalary " +
            "FROM Employee e " +
            "GROUP BY e.department " +
            "ORDER BY e.department")
    List<DepartmentSummary> findDepartmentSummaries();
}
