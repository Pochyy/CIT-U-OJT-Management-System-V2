package com.citu.ojt.supervisor.api;

import com.citu.ojt.supervisor.domain.CompanySupervisor;

import java.time.LocalDateTime;

public record CompanySupervisorResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String position,
        LocalDateTime createdAt
) {

    public static CompanySupervisorResponse from(CompanySupervisor supervisor) {
        return new CompanySupervisorResponse(
                supervisor.getId(),
                supervisor.getFirstName(),
                supervisor.getLastName(),
                supervisor.getEmail(),
                supervisor.getPhone(),
                supervisor.getPosition(),
                supervisor.getCreatedAt()
        );
    }
}
