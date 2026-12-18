package com.skillswap.backend.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank(message = "Please enter your university email.")
        @Email(message = "Please enter a valid email address.") String email,
        @NotBlank(message = "Please enter a password.")
        @Size(min = 8, message = "The password must be at least 8 characters.") String password,
        @NotBlank(message = "Please enter your full name.")
        @Size(max = 100, message = "The full name can be at most 100 characters.") String fullName,
        @NotNull(message = "Choose a department.") Integer departmentId,
        @NotNull(message = "Please enter your year of study.")
        @Min(value = 1, message = "The year of study must be from 1 to 6.")
        @Max(value = 6, message = "The year of study must be from 1 to 6.") Short yearOfStudy) {}
