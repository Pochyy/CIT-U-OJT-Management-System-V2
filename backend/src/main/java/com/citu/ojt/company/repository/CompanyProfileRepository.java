package com.citu.ojt.company.repository;

import com.citu.ojt.company.domain.CompanyProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyProfileRepository extends JpaRepository<CompanyProfile, Long> {

    Optional<CompanyProfile> findByUser_Id(Long userId);
}
