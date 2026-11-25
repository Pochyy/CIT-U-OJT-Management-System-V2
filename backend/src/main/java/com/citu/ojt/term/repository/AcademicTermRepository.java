package com.citu.ojt.term.repository;

import com.citu.ojt.term.domain.AcademicTerm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicTermRepository extends JpaRepository<AcademicTerm, Long> {

    List<AcademicTerm> findAllByOrderByStartDateDesc();

    Optional<AcademicTerm> findFirstByActiveTrue();

    List<AcademicTerm> findByActiveTrue();
}
