package com.staffsphere.dto;

import java.math.BigDecimal;

/**
 * Employee count and average salary for a single department (computed from the database).
 */
public class DepartmentStats {

    private String department;
    private long employeeCount;
    private BigDecimal averageSalary;

    public DepartmentStats(String department, long employeeCount, BigDecimal averageSalary) {
        this.department = department;
        this.employeeCount = employeeCount;
        this.averageSalary = averageSalary;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public long getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(long employeeCount) {
        this.employeeCount = employeeCount;
    }

    public BigDecimal getAverageSalary() {
        return averageSalary;
    }

    public void setAverageSalary(BigDecimal averageSalary) {
        this.averageSalary = averageSalary;
    }
}
