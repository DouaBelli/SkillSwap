package com.skillswap.backend.dto;

import jakarta.validation.constraints.*;

public record ForgotRequest(
        @NotBlank(message = "Please enter your university email.")
        @Email(message = "Please enter a valid email address.") String email) {}
