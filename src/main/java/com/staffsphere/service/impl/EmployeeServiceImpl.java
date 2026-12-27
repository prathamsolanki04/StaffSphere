package com.staffsphere.service.impl;

import com.staffsphere.dto.DepartmentStats;
import com.staffsphere.dto.EmployeeRequest;
import com.staffsphere.dto.EmployeeResponse;
import com.staffsphere.dto.EmployeeStatistics;
import com.staffsphere.entity.Employee;
import com.staffsphere.exception.DuplicateEmailException;
import com.staffsphere.exception.EmployeeNotFoundException;
import com.staffsphere.repository.DepartmentSummary;
import com.staffsphere.repository.EmployeeRepository;
import com.staffsphere.service.EmployeeService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;

    // Constructor injection: Spring supplies the repository bean automatically.
    public EmployeeServiceImpl(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> searchEmployees(String keyword, String department) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        String normalizedDepartment = department == null ? "" : department.trim();

        return employeeRepository.findByFilters(normalizedKeyword, normalizedDepartment)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployeesByDepartment(String department) {
        return searchEmployees("", department);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Integer id) {
        Employee employee = findEmployeeOrThrow(id);
        return mapToResponse(employee);
    }

    @Override
    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        String email = request.getEmail().trim();
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEmailException("An employee with email '" + email + "' already exists.");
        }

        Employee employee = new Employee();
        copyRequestToEntity(request, employee);
        Employee savedEmployee = employeeRepository.save(employee);
        return mapToResponse(savedEmployee);
    }

    @Override
    @Transactional
    public EmployeeResponse updateEmployee(Integer id, EmployeeRequest request) {
        Employee employee = findEmployeeOrThrow(id);
        String email = request.getEmail().trim();

        if (!employee.getEmail().equalsIgnoreCase(email)
                && employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateEmailException("An employee with email '" + email + "' already exists.");
        }

        copyRequestToEntity(request, employee);
        Employee savedEmployee = employeeRepository.save(employee);
        return mapToResponse(savedEmployee);
    }

    @Override
    @Transactional
    public void deleteEmployee(Integer id) {
        Employee employee = findEmployeeOrThrow(id);
        employeeRepository.delete(employee);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getDepartments() {
        return employeeRepository.findDistinctDepartments();
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeStatistics getStatistics() {
        EmployeeStatistics statistics = new EmployeeStatistics();
        statistics.setTotalEmployees(employeeRepository.count());
        statistics.setDepartmentCount(employeeRepository.countDistinctDepartments());
        statistics.setAverageSalary(roundToTwoDecimals(employeeRepository.findAverageSalary()));
        statistics.setTotalPayroll(roundToTwoDecimals(employeeRepository.findTotalPayroll()));
        statistics.setNewHiresLast30Days(employeeRepository.countJoinedSince(LocalDate.now().minusDays(30)));

        List<DepartmentStats> breakdown = employeeRepository.findDepartmentSummaries()
                .stream()
                .map(this::mapToDepartmentStats)
                .toList();
        statistics.setDepartmentBreakdown(breakdown);

        return statistics;
    }

    private Employee findEmployeeOrThrow(Integer id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    private void copyRequestToEntity(EmployeeRequest request, Employee employee) {
        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setEmail(request.getEmail().trim().toLowerCase());
        employee.setPhone(request.getPhone().trim());
        employee.setDepartment(request.getDepartment().trim());
        employee.setDesignation(request.getDesignation().trim());
        employee.setSalary(request.getSalary());
        employee.setJoiningDate(request.getJoiningDate());
    }

    private EmployeeResponse mapToResponse(Employee employee) {
        EmployeeResponse response = new EmployeeResponse();
        response.setId(employee.getId());
        response.setFirstName(employee.getFirstName());
        response.setLastName(employee.getLastName());
        response.setEmail(employee.getEmail());
        response.setPhone(employee.getPhone());
        response.setDepartment(employee.getDepartment());
        response.setDesignation(employee.getDesignation());
        response.setSalary(employee.getSalary());
        response.setJoiningDate(employee.getJoiningDate());
        return response;
    }

    private DepartmentStats mapToDepartmentStats(DepartmentSummary summary) {
        return new DepartmentStats(
                summary.getDepartment(),
                summary.getEmployeeCount(),
                roundToTwoDecimals(summary.getAverageSalary()));
    }

    private BigDecimal roundToTwoDecimals(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
