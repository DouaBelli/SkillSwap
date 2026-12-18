package com.skillswap.backend.dto;

import jakarta.validation.constraints.*;

public record LoginRequest(
        @NotBlank(message = "Please enter your university email.")
        @Email(message = "Please enter a valid email address.") String email,
        @NotBlank(message = "Please enter your password.") String password) {}
