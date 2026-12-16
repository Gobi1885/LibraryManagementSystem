package com.wyntrix.library.dto;

import com.wyntrix.library.domain.Role;

public record UserRequest(
        @jakarta.validation.constraints.NotBlank(message = "Name is required")
        @jakarta.validation.constraints.Size(max = 120, message = "Name is too long") String name,
        @jakarta.validation.constraints.NotBlank(message = "Email is required")
        @jakarta.validation.constraints.Email(message = "Enter a valid email address")
        @jakarta.validation.constraints.Size(max = 160, message = "Email is too long") String email,
        @jakarta.validation.constraints.Size(max = 30, message = "Phone is too long") String phone,
        Role role) {
}
