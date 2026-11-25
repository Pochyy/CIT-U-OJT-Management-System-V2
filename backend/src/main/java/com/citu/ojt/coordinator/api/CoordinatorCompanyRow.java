package com.citu.ojt.coordinator.api;

import com.citu.ojt.company.domain.CompanyProfile;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CoordinatorCompanyRow(
        Long id,
        Long userId,
        String companyName,
        String email,
        String industry,
        String companySize,
        String website,
        String phone,
        String address,
        String about,
        String userStatus,
        String verificationStatus,
        LocalDateTime verifiedAt,
        String moaReference,
        LocalDate moaValidFrom,
        LocalDate moaValidUntil,
        LocalDateTime createdAt
) {

    public static CoordinatorCompanyRow from(CompanyProfile company) {
        return new CoordinatorCompanyRow(
                company.getId(),
                company.getUser().getId(),
                company.getCompanyName(),
                company.getUser().getEmail(),
                company.getIndustry(),
                company.getCompanySize(),
                company.getWebsite(),
                company.getPhone(),
                company.getAddress(),
                company.getAbout(),
                company.getUser().getStatus().name(),
                company.getVerificationStatus(),
                company.getVerifiedAt(),
                company.getMoaReference(),
                company.getMoaValidFrom(),
                company.getMoaValidUntil(),
                company.getCreatedAt()
        );
    }
}
