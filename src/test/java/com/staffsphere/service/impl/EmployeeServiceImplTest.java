package com.staffsphere.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.staffsphere.dto.EmployeeRequest;
import com.staffsphere.dto.EmployeeResponse;
import com.staffsphere.dto.EmployeeStatistics;
import com.staffsphere.entity.Employee;
import com.staffsphere.exception.DuplicateEmailException;
import com.staffsphere.exception.ResourceNotFoundException;
import com.staffsphere.repository.DepartmentSummary;
import com.staffsphere.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    private EmployeeServiceImpl employeeService;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeServiceImpl(employeeRepository);
    }

    @Test
    void createEmployee_savesEmployeeAndReturnsResponse() {
        EmployeeRequest request = buildRequest("Aarav@Example.com");
        when(employeeRepository.existsByEmailIgnoreCase("Aarav@Example.com")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee employee = invocation.getArgument(0);
            employee.setId(10);
            return employee;
        });

        EmployeeResponse response = employeeService.createEmployee(request);

        assertThat(response.getId()).isEqualTo(10);
        assertThat(response.getEmail()).isEqualTo("aarav@example.com");
        assertThat(response.getFirstName()).isEqualTo("Aarav");
        assertThat(response.getSalary()).isEqualByComparingTo("85000.50");
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    void createEmployee_throwsDuplicateEmailException() {
        EmployeeRequest request = buildRequest("aarav@example.com");
        when(employeeRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.createEmployee(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("already exists");
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void updateEmployee_updatesExistingEmployee() {
        Employee existing = buildEntity(5, "aarav@example.com");
        EmployeeRequest request = buildRequest("new.email@example.com");
        request.setDesignation("Senior Engineer");
        when(employeeRepository.findById(5)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailIgnoreCaseAndIdNot("new.email@example.com", 5)).thenReturn(false);
        when(employeeRepository.save(existing)).thenReturn(existing);

        EmployeeResponse response = employeeService.updateEmployee(5, request);

        assertThat(response.getId()).isEqualTo(5);
        assertThat(response.getEmail()).isEqualTo("new.email@example.com");
        assertThat(response.getDesignation()).isEqualTo("Senior Engineer");
    }

    @Test
    void updateEmployee_throwsWhenEmailBelongsToAnotherEmployee() {
        Employee existing = buildEntity(5, "aarav@example.com");
        EmployeeRequest request = buildRequest("taken@example.com");
        when(employeeRepository.findById(5)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailIgnoreCaseAndIdNot("taken@example.com", 5)).thenReturn(true);

        assertThatThrownBy(() -> employeeService.updateEmployee(5, request))
                .isInstanceOf(DuplicateEmailException.class);
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void getEmployeeById_throwsWhenNotFound() {
        when(employeeRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeById(99))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void deleteEmployee_throwsWhenNotFound() {
        when(employeeRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.deleteEmployee(99))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(employeeRepository, never()).delete(any(Employee.class));
    }

    @Test
    void searchEmployees_passesNormalizedFiltersToRepository() {
        when(employeeRepository.findByFilters("aarav", "Engineering")).thenReturn(List.of());

        employeeService.searchEmployees("  aarav  ", " Engineering ");

        verify(employeeRepository).findByFilters("aarav", "Engineering");
    }

    @Test
    void getAllEmployees_returnsMappedResponses() {
        when(employeeRepository.findAll(any(Sort.class))).thenReturn(List.of(buildEntity(1, "a@example.com")));

        List<EmployeeResponse> responses = employeeService.getAllEmployees();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getFirstName()).isEqualTo("Aarav");
    }

    @Test
    void getStatistics_returnsDatabaseComputedValues() {
        DepartmentSummary summary = new DepartmentSummary() {
            @Override
            public String getDepartment() {
                return "Engineering";
            }

            @Override
            public long getEmployeeCount() {
                return 2;
            }

            @Override
            public BigDecimal getAverageSalary() {
                return new BigDecimal("80000.005");
            }
        };
        when(employeeRepository.count()).thenReturn(2L);
        when(employeeRepository.countDistinctDepartments()).thenReturn(1L);
        when(employeeRepository.findAverageSalary()).thenReturn(new BigDecimal("80000"));
        when(employeeRepository.findTotalPayroll()).thenReturn(new BigDecimal("160000"));
        when(employeeRepository.countJoinedSince(any(LocalDate.class))).thenReturn(1L);
        when(employeeRepository.findDepartmentSummaries()).thenReturn(List.of(summary));

        EmployeeStatistics statistics = employeeService.getStatistics();

        assertThat(statistics.getTotalEmployees()).isEqualTo(2);
        assertThat(statistics.getDepartmentCount()).isEqualTo(1);
        assertThat(statistics.getAverageSalary()).isEqualByComparingTo("80000.00");
        assertThat(statistics.getTotalPayroll()).isEqualByComparingTo("160000.00");
        assertThat(statistics.getNewHiresLast30Days()).isEqualTo(1);
        assertThat(statistics.getDepartmentBreakdown()).hasSize(1);
        assertThat(statistics.getDepartmentBreakdown().get(0).getAverageSalary())
                .isEqualByComparingTo("80000.01");
    }

    private EmployeeRequest buildRequest(String email) {
        EmployeeRequest request = new EmployeeRequest();
        request.setFirstName("Aarav");
        request.setLastName("Sharma");
        request.setEmail(email);
        request.setPhone("+1 555 010 2345");
        request.setDepartment("Engineering");
        request.setDesignation("Software Engineer");
        request.setSalary(new BigDecimal("85000.50"));
        request.setJoiningDate(LocalDate.of(2026, 1, 15));
        return request;
    }

    private Employee buildEntity(Integer id, String email) {
        Employee employee = new Employee();
        employee.setId(id);
        employee.setFirstName("Aarav");
        employee.setLastName("Sharma");
        employee.setEmail(email);
        employee.setPhone("+1 555 010 2345");
        employee.setDepartment("Engineering");
        employee.setDesignation("Software Engineer");
        employee.setSalary(new BigDecimal("85000.50"));
        employee.setJoiningDate(LocalDate.of(2026, 1, 15));
        return employee;
    }
}
