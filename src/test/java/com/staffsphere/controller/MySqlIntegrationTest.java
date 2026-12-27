package com.staffsphere.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.staffsphere.entity.Employee;
import com.staffsphere.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Opt-in integration test against a real MySQL 8 server.
 * Enable with:
 *   $env:STAFFSPHERE_MYSQL_TEST = "true"
 *   $env:DB_USERNAME = "your_user"
 *   $env:DB_PASSWORD = "your_password"
 *   .\mvnw.cmd test
 * Only records created by this test are removed; existing data is left untouched.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("mysql-test")
@EnabledIfEnvironmentVariable(named = "STAFFSPHERE_MYSQL_TEST", matches = "true")
class MySqlIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    private final List<Integer> createdIds = new ArrayList<>();

    @AfterEach
    void removeTestRecords() {
        createdIds.forEach(employeeRepository::deleteById);
        createdIds.clear();
    }

    @Test
    void crudSearchAndPersistenceWorkAgainstRealMySql() throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String email = "mysql." + unique + "@staffsphere.test";
        String department = "QA-" + unique;

        long baselineCount = employeeRepository.count();
        BigDecimal baselinePayroll = employeeRepository.findTotalPayroll();

        MvcResult createdResult = mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("Meera", "Iyer", email, department, "75500.25", "2026-02-10")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andReturn();

        int id = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asInt();
        createdIds.add(id);

        // Verify the row was actually persisted in MySQL, not just returned from memory.
        Employee persisted = employeeRepository.findById(id).orElseThrow();
        assertThat(persisted.getEmail()).isEqualTo(email);
        assertThat(persisted.getSalary()).isEqualByComparingTo(new BigDecimal("75500.25"));

        mockMvc.perform(get("/api/employees/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Meera"));

        mockMvc.perform(get("/api/employees/search").param("keyword", unique))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/employees/department/" + department))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value(email));

        MvcResult statsResult = mockMvc.perform(get("/api/employees/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmployees").value(baselineCount + 1))
                .andReturn();
        BigDecimal actualPayroll = objectMapper.readTree(statsResult.getResponse().getContentAsString())
                .get("totalPayroll").decimalValue();
        assertThat(actualPayroll).isEqualByComparingTo(baselinePayroll.add(new BigDecimal("75500.25")));

        mockMvc.perform(put("/api/employees/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("Meera", "Iyer", email, department, "81000.00", "2026-02-10")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salary").value(81000.00));

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("Other", "Person", email.toUpperCase(), "Finance", "50000", "2026-01-01")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"));

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("", "", "invalid-email", department, "-1", "2099-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.firstName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.salary").exists());

        mockMvc.perform(get("/api/employees/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Employee not found with id: 999999"));

        mockMvc.perform(delete("/api/employees/" + id))
                .andExpect(status().isNoContent());

        assertThat(employeeRepository.findById(id)).isEmpty();
        createdIds.remove(Integer.valueOf(id));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("StaffSphere")));
    }

    private String payload(String first, String last, String email, String department,
                           String salary, String joiningDate) throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("firstName", first);
        map.put("lastName", last);
        map.put("email", email);
        map.put("phone", "+1 555 010 1111");
        map.put("department", department);
        map.put("designation", "QA Engineer");
        map.put("salary", new BigDecimal(salary));
        map.put("joiningDate", LocalDate.parse(joiningDate).toString());
        return objectMapper.writeValueAsString(map);
    }
}
