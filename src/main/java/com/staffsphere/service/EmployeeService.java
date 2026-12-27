package com.staffsphere.service;

import com.staffsphere.dto.EmployeeRequest;
import com.staffsphere.dto.EmployeeResponse;
import com.staffsphere.dto.EmployeeStatistics;
import java.util.List;

/**
 * Business operations exposed to the controller layer.
 */
public interface EmployeeService {

    List<EmployeeResponse> getAllEmployees();

    List<EmployeeResponse> searchEmployees(String keyword, String department);

    List<EmployeeResponse> getEmployeesByDepartment(String department);

    EmployeeResponse getEmployeeById(Integer id);

    EmployeeResponse createEmployee(EmployeeRequest request);

    EmployeeResponse updateEmployee(Integer id, EmployeeRequest request);

    void deleteEmployee(Integer id);

    List<String> getDepartments();

    EmployeeStatistics getStatistics();
}
