package com.staffsphere.repository;

import java.math.BigDecimal;

/**
 * Spring Data projection interface for the grouped department query.
 */
public interface DepartmentSummary {

    String getDepartment();

    long getEmployeeCount();

    BigDecimal getAverageSalary();
}
