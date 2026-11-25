package com.citu.ojt.profile.api;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProfileResponse(
        Long id,
        String email,
        boolean emailVerified,
        String firstName,
        String lastName,
        String role,
        String status,
        StudentDetails student,
        CompanyDetails company,
        CoordinatorDetails coordinator
) {

    public record StudentDetails(
            Long id,
            String studentNumber,
            String program,
            Integer yearLevel,
            String department,
            String phone,
            String verificationStatus,
            LocalDateTime verifiedAt
    ) {
    }

    public record CompanyDetails(
            Long id,
            String companyName,
            String industry,
            String companySize,
            String website,
            String phone,
            String address,
            String about,
            String verificationStatus,
            LocalDateTime verifiedAt,
            String moaReference,
            LocalDate moaValidFrom,
            LocalDate moaValidUntil
    ) {
    }

    public record CoordinatorDetails(
            Long id,
            String employeeNumber,
            String department,
            String program,
            String officeHours,
            String campus
    ) {
    }
}
