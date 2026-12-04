package com.example.jwt.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private static final List<Map<String, Object>> EMPLOYEES = List.of(
            Map.of("id", 1, "name", "Rahul", "email", "rahul@example.com", "department", "IT"),
            Map.of("id", 2, "name", "Amit", "email", "amit@example.com", "department", "Finance"),
            Map.of("id", 3, "name", "Priya", "email", "priya@example.com", "department", "HR")
    );

    @GetMapping
    public List<Map<String, Object>> getEmployees() {
        return EMPLOYEES;
    }

    @GetMapping("/{id}")
    public Map<String, Object> getEmployee(@PathVariable int id) {
        return EMPLOYEES.stream()
                .filter(employee -> employee.get("id").equals(id))
                .findFirst()
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    @ResponseStatus(org.springframework.http.HttpStatus.NOT_FOUND)
    static class EmployeeNotFoundException extends RuntimeException {
        EmployeeNotFoundException(int id) {
            super("Employee not found: " + id);
        }
    }
}
