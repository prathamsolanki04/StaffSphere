package com.staffsphere.controller;

import com.staffsphere.dto.EmployeeRequest;
import com.staffsphere.dto.EmployeeResponse;
import com.staffsphere.dto.EmployeeStatistics;
import com.staffsphere.service.EmployeeService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    // GET /api/employees?keyword=...&department=...
    // Passing no parameters returns all employees.
    @GetMapping
    public List<EmployeeResponse> getEmployees(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String department) {
        return employeeService.searchEmployees(keyword, department);
    }

    // GET /api/employees/search?keyword=value
    @GetMapping("/search")
    public List<EmployeeResponse> searchEmployees(@RequestParam String keyword) {
        return employeeService.searchEmployees(keyword, null);
    }

    // GET /api/employees/department/{department}
    @GetMapping("/department/{department}")
    public List<EmployeeResponse> getEmployeesByDepartment(@PathVariable String department) {
        return employeeService.getEmployeesByDepartment(department);
    }

    @GetMapping("/departments")
    public List<String> getDepartments() {
        return employeeService.getDepartments();
    }

    @GetMapping("/statistics")
    public EmployeeStatistics getStatistics() {
        return employeeService.getStatistics();
    }

    @GetMapping("/{id}")
    public EmployeeResponse getEmployeeById(@PathVariable Integer id) {
        return employeeService.getEmployeeById(id);
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = employeeService.createEmployee(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/employees/" + created.getId()))
                .body(created);
    }

    @PutMapping("/{id}")
    public EmployeeResponse updateEmployee(@PathVariable Integer id,
                                           @Valid @RequestBody EmployeeRequest request) {
        return employeeService.updateEmployee(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable Integer id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }
}
