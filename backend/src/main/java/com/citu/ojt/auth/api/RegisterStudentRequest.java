package com.citu.ojt.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterStudentRequest(
        @NotBlank @Size(max = 50) String studentNumber,
        @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(min = 10, max = 72) String password,
        @NotBlank String confirmPassword,
        @Size(max = 150) String program,
        @Min(1) @Max(6) Integer yearLevel,
        @Size(max = 150) String department,
        @Size(max = 50) String phone
) {
}
