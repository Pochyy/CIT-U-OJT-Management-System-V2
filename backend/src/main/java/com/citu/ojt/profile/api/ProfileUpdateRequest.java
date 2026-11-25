package com.citu.ojt.profile.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @Email @Size(max = 255) String email,
        @Size(max = 150) String program,
        @Min(1) @Max(6) Integer yearLevel,
        @Size(max = 150) String department,
        @Size(max = 50) String phone,
        @Size(max = 180) String companyName,
        @Size(max = 120) String industry,
        @Size(max = 50) String companySize,
        @Size(max = 255) String website,
        @Size(max = 255) String address,
        @Size(max = 2000) String about
) {
}
