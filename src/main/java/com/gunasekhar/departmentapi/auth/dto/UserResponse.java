package com.gunasekhar.departmentapi.auth.dto;

import com.gunasekhar.departmentapi.user.Role;
import com.gunasekhar.departmentapi.user.UserAccount;

public record UserResponse(String username, String email, Role role) {

    public static UserResponse from(UserAccount user) {
        return new UserResponse(user.getUsername(), user.getEmail(), user.getRole());
    }
}
