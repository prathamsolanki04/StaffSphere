package com.staffsphere.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.staffsphere.repository.EmployeeRepository;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmployeeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @BeforeEach
    void cleanDatabase() {
        employeeRepository.deleteAll();
    }

    @Test
    void fullCrudLifecycle() throws Exception {
        MvcResult createdResult = mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload("Aarav", "Sharma", "aarav@example.com", "Engineering", "80000.00", "2026-01-15")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("Aarav"))
                .andExpect(jsonPath("$.email").value("aarav@example.com"))
                .andExpect(jsonPath("$.salary").value(80000.00))
                .andExpect(jsonPath("$.joiningDate").value("2026-01-15"))
                .andReturn();

        int id = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/api/employees/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Sharma"));

        mockMvc.perform(put("/api/employees/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload("Aarav", "Sharma", "aarav@example.com", "Engineering", "95000.50", "2026-01-15")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salary").value(95000.50))
                .andExpect(jsonPath("$.department").value("Engineering"));

        mockMvc.perform(delete("/api/employees/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employees/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void searchFilterDepartmentsAndStatisticsUseDatabaseRecords() throws Exception {
        createEmployee("Aarav", "Sharma", "aarav@example.com", "Engineering", "80000.00", "2026-01-10");
        createEmployee("Priya", "Nair", "priya@example.com", "Engineering", "90000.00", LocalDate.now().minusDays(5).toString());
        createEmployee("Rohan", "Verma", "rohan@company.org", "Finance", "70000.00", "2025-06-01");

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get("/api/employees").param("keyword", "aarav"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("aarav@example.com"));

        mockMvc.perform(get("/api/employees").param("keyword", "NAIR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/employees").param("keyword", "company.org"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Rohan"));

        mockMvc.perform(get("/api/employees").param("keyword", "Aarav Sharma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/employees").param("department", "engineering"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/employees").param("keyword", "priya").param("department", "Finance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/employees/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("Engineering"))
                .andExpect(jsonPath("$[1]").value("Finance"));

        mockMvc.perform(get("/api/employees/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmployees").value(3))
                .andExpect(jsonPath("$.departmentCount").value(2))
                .andExpect(jsonPath("$.averageSalary").value(80000.00))
                .andExpect(jsonPath("$.totalPayroll").value(240000.00))
                .andExpect(jsonPath("$.newHiresLast30Days").value(1))
                .andExpect(jsonPath("$.departmentBreakdown.length()").value(2))
                .andExpect(jsonPath("$.departmentBreakdown[0].department").value("Engineering"))
                .andExpect(jsonPath("$.departmentBreakdown[0].employeeCount").value(2))
                .andExpect(jsonPath("$.departmentBreakdown[0].averageSalary").value(85000.00));
    }

    @Test
    void dedicatedSearchAndDepartmentEndpointsWork() throws Exception {
        createEmployee("Aarav", "Sharma", "aarav@example.com", "Engineering", "80000.00", "2026-01-10");
        createEmployee("Priya", "Nair", "priya@example.com", "Engineering", "90000.00", "2026-01-12");
        createEmployee("Rohan", "Verma", "rohan@company.org", "Finance", "70000.00", "2025-06-01");

        mockMvc.perform(get("/api/employees/search").param("keyword", "priya"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("priya@example.com"));

        mockMvc.perform(get("/api/employees/search").param("keyword", "company.org"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Rohan"));

        mockMvc.perform(get("/api/employees/search").param("keyword", "missing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/employees/department/Engineering"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/employees/department/finance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].department").value("Finance"));

        mockMvc.perform(get("/api/employees/department/HR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void nonExistingEmployeeReturns404ForGetPutAndDelete() throws Exception {
        String payload = jsonPayload("Aarav", "Sharma", "missing@example.com",
                "Engineering", "80000.00", "2026-01-10");

        mockMvc.perform(get("/api/employees/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Employee not found with id: 99999"));

        mockMvc.perform(put("/api/employees/99999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));

        mockMvc.perform(delete("/api/employees/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void validationErrorsReturn400WithFieldMessages() throws Exception {
        Map<String, Object> invalid = buildPayload("", "", "not-an-email", "Engineering", "-100", "2099-01-01");

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.validationErrors.firstName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.salary").exists())
                .andExpect(jsonPath("$.validationErrors.joiningDate").exists());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        createEmployee("Aarav", "Sharma", "aarav@example.com", "Engineering", "80000.00", "2026-01-10");

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload("Another", "Person", "AARAV@example.com", "Finance", "60000.00", "2026-02-01")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    void malformedDateReturns400() throws Exception {
        String body = "{\"firstName\":\"Aarav\",\"lastName\":\"Sharma\",\"email\":\"a@example.com\"," +
                "\"phone\":\"5551234\",\"department\":\"IT\",\"designation\":\"Dev\"," +
                "\"salary\":50000,\"joiningDate\":\"15-01-2026\"}";

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void frontendStaticFilesAreServedBySpringBoot() throws Exception {
        // MockMvc does not follow servlet forwards, so index.html is requested directly here.
        // A real-Tomcat check of "/" is covered by ApplicationSmokeTest.
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("StaffSphere")));

        mockMvc.perform(get("/css/style.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/js/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/employees")));
    }

    private void createEmployee(String first, String last, String email, String department,
                                String salary, String joiningDate) throws Exception {
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload(first, last, email, department, salary, joiningDate)))
                .andExpect(status().isCreated());
    }

    private String jsonPayload(String first, String last, String email, String department,
                               String salary, String joiningDate) throws Exception {
        return objectMapper.writeValueAsString(
                buildPayload(first, last, email, department, salary, joiningDate));
    }

    private Map<String, Object> buildPayload(String first, String last, String email, String department,
                                             String salary, String joiningDate) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("firstName", first);
        map.put("lastName", last);
        map.put("email", email);
        map.put("phone", "+1 555 010 2345");
        map.put("department", department);
        map.put("designation", "Software Engineer");
        map.put("salary", new java.math.BigDecimal(salary));
        map.put("joiningDate", joiningDate);
        return map;
    }
}
