package com.citu.ojt.coordinator.repository;

import com.citu.ojt.coordinator.domain.CoordinatorInvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CoordinatorInviteRepository extends JpaRepository<CoordinatorInvite, Long> {

    Optional<CoordinatorInvite> findByTokenHash(String tokenHash);

    boolean existsByEmailIgnoreCaseAndUsedAtIsNull(String email);

    List<CoordinatorInvite> findAllByOrderByCreatedAtDesc();
}
