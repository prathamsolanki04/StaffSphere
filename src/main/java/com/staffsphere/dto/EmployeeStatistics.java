package com.staffsphere.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Dashboard metrics calculated from real employee records in the database.
 */
public class EmployeeStatistics {

    private long totalEmployees;
    private long departmentCount;
    private BigDecimal averageSalary;
    private BigDecimal totalPayroll;
    private long newHiresLast30Days;
    private List<DepartmentStats> departmentBreakdown = new ArrayList<>();

    public long getTotalEmployees() {
        return totalEmployees;
    }

    public void setTotalEmployees(long totalEmployees) {
        this.totalEmployees = totalEmployees;
    }

    public long getDepartmentCount() {
        return departmentCount;
    }

    public void setDepartmentCount(long departmentCount) {
        this.departmentCount = departmentCount;
    }

    public BigDecimal getAverageSalary() {
        return averageSalary;
    }

    public void setAverageSalary(BigDecimal averageSalary) {
        this.averageSalary = averageSalary;
    }

    public BigDecimal getTotalPayroll() {
        return totalPayroll;
    }

    public void setTotalPayroll(BigDecimal totalPayroll) {
        this.totalPayroll = totalPayroll;
    }

    public long getNewHiresLast30Days() {
        return newHiresLast30Days;
    }

    public void setNewHiresLast30Days(long newHiresLast30Days) {
        this.newHiresLast30Days = newHiresLast30Days;
    }

    public List<DepartmentStats> getDepartmentBreakdown() {
        return departmentBreakdown;
    }

    public void setDepartmentBreakdown(List<DepartmentStats> departmentBreakdown) {
        this.departmentBreakdown = departmentBreakdown;
    }
}
