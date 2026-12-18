package com.skillswap.backend.dto;

import jakarta.validation.constraints.*;

public record VerifyRequest(
        @NotBlank(message = "Please enter your university email.")
        @Email(message = "Please enter a valid email address.") String email,
        @NotBlank(message = "Please enter the 6-digit code.")
        @Pattern(regexp = "\\d{6}", message = "The code must be 6 digits.") String code) {}
