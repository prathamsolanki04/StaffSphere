package com.staffsphere.exception;

/**
 * Raised when an employee ID does not exist in the database.
 * Extends ResourceNotFoundException so generic resource handlers stay compatible.
 */
public class EmployeeNotFoundException extends ResourceNotFoundException {

    public EmployeeNotFoundException(Integer id) {
        super("Employee not found with id: " + id);
    }

    public EmployeeNotFoundException(String message) {
        super(message);
    }
}
