package com.citu.ojt.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterCompanyRequest(
        @NotBlank @Size(max = 180) String companyName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(min = 10, max = 72) String password,
        @NotBlank String confirmPassword,
        @Size(max = 50) String phone,
        @Size(max = 255) String address
) {
}
