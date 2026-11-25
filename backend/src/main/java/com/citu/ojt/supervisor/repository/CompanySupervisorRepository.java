package com.citu.ojt.supervisor.repository;

import com.citu.ojt.supervisor.domain.CompanySupervisor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanySupervisorRepository extends JpaRepository<CompanySupervisor, Long> {

    List<CompanySupervisor> findByCompany_IdOrderByLastNameAscFirstNameAsc(Long companyId);

    Optional<CompanySupervisor> findByIdAndCompany_Id(Long id, Long companyId);

    boolean existsByCompany_IdAndEmailIgnoreCase(Long companyId, String email);

    boolean existsByCompany_IdAndEmailIgnoreCaseAndIdNot(Long companyId, String email, Long id);

    long countByCompany_Id(Long companyId);
}
