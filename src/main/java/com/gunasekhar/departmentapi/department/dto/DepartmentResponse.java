package com.gunasekhar.departmentapi.department.dto;

import com.gunasekhar.departmentapi.department.Department;

public record DepartmentResponse(Long id, String name, String address, String code) {

    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getAddress(),
                department.getCode());
    }
}
