package com.citu.ojt.coordinator.repository;

import com.citu.ojt.coordinator.domain.CoordinatorProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CoordinatorProfileRepository extends JpaRepository<CoordinatorProfile, Long> {

    Optional<CoordinatorProfile> findByUser_Id(Long userId);
}
